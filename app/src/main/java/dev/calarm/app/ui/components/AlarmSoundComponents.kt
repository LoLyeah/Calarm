package dev.calarm.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.service.AlarmSoundCategory
import dev.calarm.app.service.AlarmSoundManager
import dev.calarm.app.service.AlarmSoundOption
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val LocalAlarmSoundManager = staticCompositionLocalOf<AlarmSoundManager?> { null }

@Composable
fun AlarmSoundSelectorRow(
    title: String,
    selectedUri: String?,
    selectedTitle: String?,
    accentColor: Color,
    onAccentColor: Color,
    onSelectSound: (uri: String?, title: String?) -> Unit,
    modifier: Modifier = Modifier,
    allowUseTierDefault: Boolean = false,
    tierDefaultUri: String? = null,
    tierDefaultTitle: String? = null,
    onError: ((String) -> Unit)? = null,
    onVolumeChanged: (() -> Unit)? = null
) {
    val soundManager = LocalAlarmSoundManager.current
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val haptics = LocalHapticFeedback.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)

    var showPicker by remember { mutableStateOf(false) }

    val previewingUri by (soundManager?.previewingUri?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })

    val isUsingTierDefault = allowUseTierDefault && selectedUri.isNullOrBlank()
    val effectivePreviewUri = when {
        isUsingTierDefault -> tierDefaultUri?.takeIf { it.isNotBlank() } ?: AlarmSoundTokens.SYSTEM_DEFAULT_URI
        selectedUri.isNullOrBlank() -> AlarmSoundTokens.SYSTEM_DEFAULT_URI
        else -> selectedUri
    }
    val isPreviewingThis = previewingUri == effectivePreviewUri

    val displayLabel = remember(selectedUri, selectedTitle, isUsingTierDefault, tierDefaultUri, tierDefaultTitle, soundManager) {
        if (isUsingTierDefault) {
            val baseTitle = soundManager?.resolveDisplayTitle(tierDefaultUri, tierDefaultTitle)
                ?: tierDefaultTitle?.takeIf { it.isNotBlank() }
                ?: AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
            "Tier default · $baseTitle"
        } else {
            soundManager?.resolveDisplayTitle(selectedUri, selectedTitle)
                ?: selectedTitle?.takeIf { it.isNotBlank() }
                ?: AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .border(0.75.dp, semanticColors.hairlineBorder, RoundedCornerShape(16.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showPicker = true
            }
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = if (isLight) 0.14f else 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPreviewingThis) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = adaptedAccent,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = displayLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (soundManager != null) {
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    soundManager.startPreview(effectivePreviewUri)
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isPreviewingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPreviewingThis) "Stop sound preview" else "Preview $displayLabel",
                    tint = adaptedAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }

    if (showPicker) {
        AlarmSoundPickerSheet(
            title = title,
            initialUri = selectedUri,
            initialTitle = selectedTitle,
            accentColor = accentColor,
            onAccentColor = onAccentColor,
            allowUseTierDefault = allowUseTierDefault,
            tierDefaultUri = tierDefaultUri,
            tierDefaultTitle = tierDefaultTitle,
            onConfirm = { uri, label ->
                onSelectSound(uri, label)
                showPicker = false
            },
            onDismiss = { showPicker = false },
            onError = onError,
            onVolumeChanged = onVolumeChanged
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlarmSoundPickerSheet(
    title: String,
    initialUri: String?,
    initialTitle: String?,
    accentColor: Color,
    onAccentColor: Color,
    allowUseTierDefault: Boolean = false,
    tierDefaultUri: String? = null,
    tierDefaultTitle: String? = null,
    onConfirm: (uri: String?, title: String?) -> Unit,
    onDismiss: () -> Unit,
    onError: ((String) -> Unit)? = null,
    onVolumeChanged: (() -> Unit)? = null
) {
    val soundManager = LocalAlarmSoundManager.current
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var allSounds by remember { mutableStateOf<List<AlarmSoundOption>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isImporting by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    var activeCategory by remember { mutableStateOf(AlarmSoundCategory.ALARM) }

    var draftUri by remember(initialUri, allowUseTierDefault) {
        mutableStateOf(
            if (allowUseTierDefault) {
                initialUri?.takeIf { it.isNotBlank() }
            } else {
                initialUri?.takeIf { it.isNotBlank() } ?: AlarmSoundTokens.SYSTEM_DEFAULT_URI
            }
        )
    }
    var draftTitle by remember(initialTitle, initialUri, allowUseTierDefault) {
        mutableStateOf(
            if (allowUseTierDefault && initialUri.isNullOrBlank()) {
                null
            } else {
                soundManager?.resolveDisplayTitle(initialUri, initialTitle)
                    ?: initialTitle
                    ?: AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
            }
        )
    }

    var volumePair by remember {
        mutableStateOf(soundManager?.getAlarmVolumeState() ?: (5 to 7))
    }
    var showInlineVolumeControl by remember {
        mutableStateOf(volumePair.first == 0)
    }

    val previewingUri by (soundManager?.previewingUri?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })

    DisposableEffect(soundManager) {
        onDispose {
            soundManager?.stopPreview()
        }
    }

    LaunchedEffect(soundManager) {
        isLoading = true
        val loaded = soundManager?.loadAvailableSounds() ?: listOf(
            AlarmSoundOption(
                uri = AlarmSoundTokens.SYSTEM_DEFAULT_URI,
                title = AlarmSoundTokens.SYSTEM_DEFAULT_TITLE,
                category = AlarmSoundCategory.FEATURED
            ),
            AlarmSoundOption(
                uri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                title = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE,
                category = AlarmSoundCategory.FEATURED
            )
        )
        allSounds = loaded
        val matchedCategory = loaded.firstOrNull { it.uri == draftUri }?.category
        if (matchedCategory == AlarmSoundCategory.ALARM ||
            matchedCategory == AlarmSoundCategory.RINGTONE ||
            matchedCategory == AlarmSoundCategory.NOTIFICATION
        ) {
            activeCategory = matchedCategory
        }
        isLoading = false
    }

    val audioFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { pickedUri ->
        if (pickedUri != null && soundManager != null) {
            scope.launch {
                isImporting = true
                localError = null
                soundManager.importCustomAudioFile(pickedUri)
                    .onSuccess { option ->
                        draftUri = option.uri
                        draftTitle = option.title
                        soundManager.startPreview(option.uri)
                    }
                    .onFailure { err ->
                        val msg = err.message ?: "Could not load selected audio file"
                        localError = msg
                        onError?.invoke(msg)
                    }
                isImporting = false
            }
        }
    }

    val systemPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val picked = soundManager?.parseSystemRingtonePickerResult(result.data)
        if (picked != null) {
            draftUri = picked.uri
            draftTitle = picked.title
            localError = null
            soundManager.startPreview(picked.uri)
        }
    }

    val featuredSounds = remember(allSounds) {
        allSounds.filter { it.category == AlarmSoundCategory.FEATURED }
    }
    val deviceSoundsForCategory = remember(allSounds, activeCategory) {
        allSounds.filter { it.category == activeCategory }
    }
    val isCustomOrExternalSelection = remember(draftUri, allSounds) {
        val current = draftUri
        !current.isNullOrBlank() && allSounds.none { it.uri == current }
    }

    val tierDefaultDisplayTitle = remember(tierDefaultUri, tierDefaultTitle, soundManager) {
        soundManager?.resolveDisplayTitle(tierDefaultUri, tierDefaultTitle)
            ?: tierDefaultTitle?.takeIf { it.isNotBlank() }
            ?: AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
    }

    val confirmLabel = remember(draftUri, draftTitle, allowUseTierDefault) {
        if (allowUseTierDefault && draftUri.isNullOrBlank()) {
            "Use Tier Default"
        } else {
            val label = draftTitle?.takeIf { it.isNotBlank() } ?: AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
            "Use \"$label\""
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            soundManager?.stopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "sound_picker_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any tone to audition it on the alarm stream",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (soundManager != null && (showInlineVolumeControl || volumePair.first == 0)) {
                    item(key = "muted_volume_banner") {
                        val isMuted = volumePair.first == 0
                        val maxLevel = volumePair.second.coerceAtLeast(1)
                        val pct = ((volumePair.first.toFloat() / maxLevel.toFloat()) * 100f)
                            .roundToInt()
                            .coerceIn(0, 100)
                        val bannerBg = if (isMuted) {
                            semanticColors.statusWarningContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                        }
                        val bannerTint = if (isMuted) semanticColors.statusWarning else adaptedAccent
                        val sliderColor = if (isMuted) semanticColors.statusWarning else accentColor

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(bannerBg)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = null,
                                    tint = bannerTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isMuted) {
                                        "Alarm volume is muted (0%)"
                                    } else {
                                        "Alarm volume · $pct%"
                                    },
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    color = bannerTint
                                )
                            }
                            Slider(
                                value = volumePair.first.toFloat(),
                                onValueChange = { next ->
                                    val nextLevel = next.roundToInt()
                                    if (nextLevel != volumePair.first) {
                                        val wasMuted = volumePair.first == 0
                                        val updated = soundManager.setAlarmVolume(nextLevel)
                                        volumePair = updated
                                        if (updated.first == 0) {
                                            showInlineVolumeControl = true
                                        }
                                        if (wasMuted != (updated.first == 0)) {
                                            onVolumeChanged?.invoke()
                                        }
                                    }
                                },
                                onValueChangeFinished = { onVolumeChanged?.invoke() },
                                valueRange = 0f..maxLevel.toFloat(),
                                steps = (maxLevel - 1).coerceAtLeast(0),
                                colors = SliderDefaults.colors(
                                    thumbColor = sliderColor,
                                    activeTrackColor = sliderColor
                                )
                            )
                        }
                    }
                }

                if (localError != null) {
                    item(key = "import_error") {
                        Text(
                            text = localError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = semanticColors.statusDanger,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(semanticColors.statusDangerContainer)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                item(key = "external_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                audioFileLauncher.launch(arrayOf("audio/*"))
                            },
                            enabled = !isImporting && soundManager != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (isImporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AudioFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Audio File",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                soundManager?.let { mgr ->
                                    runCatching {
                                        systemPickerLauncher.launch(
                                            mgr.createSystemRingtonePickerIntent(draftUri)
                                        )
                                    }.onFailure {
                                        val msg = "System ringtone picker is unavailable on this device"
                                        localError = msg
                                        onError?.invoke(msg)
                                    }
                                }
                            },
                            enabled = !isImporting && soundManager != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "System Picker",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (allowUseTierDefault) {
                    item(key = "tier_default_option") {
                        val effectiveDefaultUri = tierDefaultUri?.takeIf { it.isNotBlank() }
                            ?: AlarmSoundTokens.SYSTEM_DEFAULT_URI
                        SoundOptionRow(
                            title = "Use Tier Default",
                            subtitle = tierDefaultDisplayTitle,
                            isSelected = draftUri.isNullOrBlank(),
                            isPreviewing = previewingUri == effectiveDefaultUri,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                draftUri = null
                                draftTitle = null
                                soundManager?.startPreview(effectiveDefaultUri)
                            },
                            onTogglePreview = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                soundManager?.startPreview(effectiveDefaultUri)
                            }
                        )
                    }
                }

                if (isCustomOrExternalSelection) {
                    item(key = "selected_custom_sound") {
                        val uri = draftUri!!
                        SoundOptionRow(
                            title = draftTitle ?: "Custom Sound",
                            subtitle = if (uri.startsWith("file://")) "Custom audio file · Direct Boot safe" else "Selected system tone",
                            isSelected = true,
                            isPreviewing = previewingUri == uri,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                soundManager?.startPreview(uri)
                            },
                            onTogglePreview = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                soundManager?.startPreview(uri)
                            }
                        )
                    }
                }

                item(key = "featured_label") {
                    Text(
                        text = "Built-in & Default",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                items(featuredSounds, key = { "featured_${it.uri}" }) { option ->
                    val isSelected = draftUri == option.uri
                    SoundOptionRow(
                        title = option.title,
                        subtitle = option.subtitle,
                        isSelected = isSelected,
                        isPreviewing = previewingUri == option.uri,
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            draftUri = option.uri
                            draftTitle = option.title
                            soundManager?.startPreview(option.uri)
                        },
                        onTogglePreview = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            soundManager?.startPreview(option.uri)
                        }
                    )
                }

                item(key = "category_tabs") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = "Device Sounds",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ExpressiveConnectedButtonGroup(
                            options = listOf(
                                AlarmSoundCategory.ALARM,
                                AlarmSoundCategory.RINGTONE,
                                AlarmSoundCategory.NOTIFICATION
                            ),
                            selectedOption = activeCategory,
                            onSelect = { activeCategory = it },
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            minHeight = 44.dp,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) { category, isSelected ->
                            Text(
                                text = category.displayName,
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

                if (isLoading) {
                    item(key = "loading_sounds") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = adaptedAccent,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                } else if (deviceSoundsForCategory.isEmpty()) {
                    item(key = "empty_category") {
                        Text(
                            text = "No ${activeCategory.displayName.lowercase()} found on this device. Try \"Audio File\" or \"System Picker\" above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                .padding(14.dp)
                        )
                    }
                } else {
                    items(deviceSoundsForCategory, key = { it.uri }) { option ->
                        val isSelected = draftUri == option.uri
                        SoundOptionRow(
                            title = option.title,
                            subtitle = option.subtitle,
                            isSelected = isSelected,
                            isPreviewing = previewingUri == option.uri,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                draftUri = option.uri
                                draftTitle = option.title
                                soundManager?.startPreview(option.uri)
                            },
                            onTogglePreview = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                soundManager?.startPreview(option.uri)
                            }
                        )
                    }
                }

                item { Spacer(Modifier.height(6.dp)) }
            }

            HorizontalDivider(color = semanticColors.hairlineBorder)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = {
                        soundManager?.stopPreview()
                        val finalUri = if (!allowUseTierDefault && draftUri == AlarmSoundTokens.SYSTEM_DEFAULT_URI) {
                            null
                        } else {
                            draftUri
                        }
                        val finalTitle = if (finalUri == null) null else draftTitle
                        onConfirm(finalUri, finalTitle)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccentColor
                    )
                ) {
                    Text(
                        text = confirmLabel,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundOptionRow(
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    isPreviewing: Boolean,
    accentColor: Color,
    onAccentColor: Color,
    onClick: () -> Unit,
    onTogglePreview: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)
    val colorSpec = calarmFastEffectsSpec<Color>()

    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            accentColor.copy(alpha = if (isLight) 0.14f else 0.22f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f)
        },
        animationSpec = colorSpec,
        label = "soundRowBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) adaptedAccent.copy(alpha = 0.65f) else semanticColors.hairlineBorder,
        animationSpec = colorSpec,
        label = "soundRowBorder"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(if (isSelected) 1.25.dp else 0.75.dp, borderColor, RoundedCornerShape(16.dp))
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (isSelected) {
                    MaterialTheme.typography.titleSmallEmphasized
                } else {
                    MaterialTheme.typography.titleSmall
                },
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    if (isPreviewing) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )
                .semantics {
                    role = Role.Button
                }
                .clickable(onClick = onTogglePreview),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = if (isPreviewing) "Stop preview" else "Preview $title",
                tint = if (isPreviewing) onAccentColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun AlarmVolumeControlPanel(
    accentColor: Color,
    onOpenSystemSoundSettings: () -> Unit,
    onVolumeChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soundManager = LocalAlarmSoundManager.current ?: return
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)

    var volumePair by remember { mutableStateOf(soundManager.getAlarmVolumeState()) }

    LifecycleResumeEffect(soundManager) {
        volumePair = soundManager.getAlarmVolumeState()
        onPauseOrDispose {
            soundManager.stopPreview()
        }
    }

    val current = volumePair.first
    val max = volumePair.second.coerceAtLeast(1)
    val pct = ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    val isMuted = current == 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isMuted) semanticColors.statusWarningContainer.copy(alpha = 0.75f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            )
            .border(
                width = 0.75.dp,
                color = if (isMuted) semanticColors.statusWarning.copy(alpha = 0.5f) else semanticColors.hairlineBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (isMuted) semanticColors.statusWarning else adaptedAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "System alarm volume",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = if (isMuted) "Muted (0%)" else "$pct%",
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = if (isMuted) semanticColors.statusWarning else adaptedAccent
            )
        }

        Slider(
            value = current.toFloat(),
            onValueChange = { next ->
                val nextLevel = next.roundToInt()
                if (nextLevel != current) {
                    val wasMuted = current == 0
                    val updated = soundManager.setAlarmVolume(nextLevel)
                    volumePair = updated
                    if (wasMuted != (updated.first == 0)) {
                        onVolumeChanged()
                    }
                }
            },
            onValueChangeFinished = onVolumeChanged,
            valueRange = 0f..max.toFloat(),
            steps = (max - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = if (isMuted) semanticColors.statusWarning else accentColor,
                activeTrackColor = if (isMuted) semanticColors.statusWarning else accentColor
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isMuted) {
                    "High alarms will be silent while muted"
                } else {
                    "Controls Android's alarm audio stream"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isMuted) semanticColors.statusWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onOpenSystemSoundSettings,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "OS Sound",
                    style = MaterialTheme.typography.labelMediumEmphasized
                )
            }
        }
    }
}
