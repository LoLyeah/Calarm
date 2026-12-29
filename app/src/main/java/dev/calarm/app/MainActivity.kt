package dev.calarm.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.transfer.TemplateTransferFormat
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmScheduler
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.service.LiveIslandManager
import dev.calarm.app.ui.CalarmViewModel
import dev.calarm.app.ui.calendar.CalendarScreen
import dev.calarm.app.ui.components.CalarmTab
import dev.calarm.app.ui.components.FloatingGlassNavBar
import dev.calarm.app.ui.components.NextUpMiniBar
import dev.calarm.app.ui.ringing.AlarmRingingActivity
import dev.calarm.app.ui.settings.SettingsScreen
import dev.calarm.app.ui.templates.TemplateEditorScreen
import dev.calarm.app.ui.templates.TemplatesScreen
import dev.calarm.app.ui.theme.CalarmTheme
import dev.calarm.app.ui.theme.DynamicAmbientBackground
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.today.DelayOptionsSheet
import dev.calarm.app.ui.today.TodayScreen
import dev.calarm.app.ui.transfer.ExportTemplatesSheet
import dev.calarm.app.ui.transfer.ImportPreviewDialog
import dev.calarm.app.ui.transfer.ImportTemplatesSheet
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: CalarmViewModel by viewModels()

    @Inject
    lateinit var alarmScheduler: AlarmScheduler

    @Inject
    lateinit var liveIslandManager: LiveIslandManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            CalarmRootApp(
                viewModel = viewModel,
                alarmScheduler = alarmScheduler,
                liveIslandManager = liveIslandManager,
                onLaunchTestAlarm = ::launchTestAlarm,
                onShareExportText = ::shareExportText,
                onCopyClipboard = ::copyToClipboard
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            val content = runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull() ?: return
            viewModel.parseImportContent(content)
        }
    }

    private fun launchTestAlarm(vibrateOnly: Boolean) {
        val payload = AlarmTriggerPayload(
            requestCode = 999999,
            templateId = "preview",
            templateName = "Calarm Preview",
            accentColorArgb = viewModel.uiState.value.activeAccentColorArgb,
            itemId = "preview_item",
            scheduledDateIso = LocalDate.now().toString(),
            title = if (vibrateOnly) "Vibrate-Only Test Alarm" else "Liquid Glass Test Alarm",
            note = "Swipe or solve to dismiss • Snooze chips ready",
            formattedTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
            entryType = EntryType.ALARM,
            alertMode = if (vibrateOnly) AlertMode.VIBRATE_ONLY else AlertMode.SOUND_AND_VIBRATE,
            vibrationPattern = VibrationPattern.ESCALATING,
            ringtoneUri = null,
            crescendoEnabled = true,
            snoozeMinutes = viewModel.uiState.value.preferences.defaultSnoozeMinutes,
            maxSnoozeCount = 3,
            snoozeCountUsed = 0,
            dismissChallenge = DismissChallenge.SLIDE
        )
        val serviceIntent = Intent(this, AlarmRingingService::class.java).apply {
            payload.writeToIntent(this)
        }
        ContextCompat.startForegroundService(this, serviceIntent)
        val uiIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            payload.writeToIntent(this)
        }
        startActivity(uiIntent)
    }

    private fun shareExportText(filename: String, mimeType: String, content: String) {
        runCatching {
            val dir = File(cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, filename).apply { writeText(content) }
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share Calarm Template"))
        }.onFailure {
            viewModel.showMessage("Could not share file: ${it.message}")
        }
    }

    private fun copyToClipboard(label: String, text: String) {
        val cm = getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        viewModel.showMessage("Copied template to clipboard")
    }
}

@Composable
private fun CalarmRootApp(
    viewModel: CalarmViewModel,
    alarmScheduler: AlarmScheduler,
    liveIslandManager: LiveIslandManager,
    onLaunchTestAlarm: (Boolean) -> Unit,
    onShareExportText: (filename: String, mimeType: String, content: String) -> Unit,
    onCopyClipboard: (label: String, text: String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val hazeState = rememberHazeState()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableStateOf(CalarmTab.TODAY) }
    var editingTemplate by remember { mutableStateOf<Pair<Boolean, AlarmTemplate?>>(false to null) }
    var previewAccentArgb by remember { mutableStateOf<Long?>(null) }
    var delaySheetInstance by remember { mutableStateOf<ResolvedAlarmInstance?>(null) }
    var exportSheetTemplates by remember { mutableStateOf<List<AlarmTemplate>?>(null) }
    var showImportSheet by remember { mutableStateOf(false) }

    var pendingSafExport by remember { mutableStateOf<Pair<TemplateTransferFormat, String>?>(null) }

    var hasNotifPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasExactPerm by remember { mutableStateOf(alarmScheduler.canScheduleExactAlarms()) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (!alarmScheduler.canScheduleExactAlarms() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (raw != null) {
                viewModel.parseImportContent(raw)
            } else {
                viewModel.showMessage("Could not read selected file")
            }
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingSafExport
        pendingSafExport = null
        if (uri != null && pending != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pending.second.toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage("Exported ${pending.first.name} file successfully")
            }.onFailure {
                viewModel.showMessage("Export failed: ${it.message}")
            }
        }
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = saveWallpaperLocally(context, uri)
                if (saved != null) {
                    viewModel.setCustomWallpaper(saved.first, saved.second)
                } else {
                    viewModel.showMessage("Could not load selected wallpaper")
                }
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val requestPermissions: () -> Unit = {
        hasExactPerm = alarmScheduler.canScheduleExactAlarms()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!hasExactPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } else {
            viewModel.showMessage("All alarm & notification permissions are active")
        }
    }

    val effectiveAccent = Color(previewAccentArgb ?: state.activeAccentColorArgb)

    CalarmTheme(
        accentColor = effectiveAccent,
        blurQuality = prefs.blurQuality,
        backgroundStyle = prefs.backgroundStyle,
        gradientPreset = prefs.gradientPreset,
        themePolarity = prefs.themePolarity,
        wallpaperUseLightText = prefs.wallpaperUseLightText,
        hazeState = hazeState
    ) {
        val isLight = LocalIsLightTheme.current
        SideEffect {
            val window = (context as? ComponentActivity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLight
            controller.isAppearanceLightNavigationBars = isLight
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. User-Selectable Backdrop + Scrolling Viewport (Haze Source)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            ) {
                DynamicAmbientBackground(
                    accentColor = effectiveAccent,
                    backgroundStyle = prefs.backgroundStyle,
                    gradientPreset = prefs.gradientPreset,
                    customWallpaperPath = prefs.customWallpaperPath,
                    wallpaperDimAlpha = prefs.wallpaperDimAlpha
                )

                if (editingTemplate.first) {
                    TemplateEditorScreen(
                        initialTemplate = editingTemplate.second,
                        use24HourClock = prefs.use24HourClock,
                        formatHourMinute = state::formatHourMinute,
                        onAccentPreviewChange = { previewAccentArgb = it },
                        onSave = { tpl ->
                            viewModel.saveTemplate(tpl)
                            editingTemplate = false to null
                        },
                        onBack = {
                            editingTemplate = false to null
                        }
                    )
                } else {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            CalarmTab.TODAY -> TodayScreen(
                                state = state,
                                needsExactAlarmPermission = !hasExactPerm,
                                needsNotificationPermission = !hasNotifPerm,
                                onRequestPermissions = requestPermissions,
                                onDelayInstance = viewModel::delayInstance,
                                onSkipInstance = viewModel::skipInstance,
                                onRestoreInstance = viewModel::restoreInstance,
                                onToggleItemEnabled = viewModel::toggleItemEnabled,
                                onOpenTemplate = { id ->
                                    val tpl = state.templates.firstOrNull { it.id == id }
                                    if (tpl != null) editingTemplate = true to tpl
                                },
                                onOpenDelaySheet = { delaySheetInstance = it }
                            )

                            CalarmTab.TEMPLATES -> TemplatesScreen(
                                state = state,
                                onCreateTemplate = { editingTemplate = true to null },
                                onEditTemplate = { editingTemplate = true to it },
                                onToggleTemplate = viewModel::toggleTemplateEnabled,
                                onDuplicateTemplate = viewModel::duplicateTemplate,
                                onDeleteTemplate = viewModel::deleteTemplate,
                                onExportTemplate = { exportSheetTemplates = listOf(it) },
                                onExportAll = { exportSheetTemplates = state.templates },
                                onOpenImport = { showImportSheet = true }
                            )

                            CalarmTab.CALENDAR -> CalendarScreen(
                                state = state,
                                onSelectMonth = viewModel::selectCalendarMonth,
                                onSelectDate = viewModel::selectCalendarDate,
                                onToggleDatePin = viewModel::toggleDateAssignment
                            )

                            CalarmTab.SETTINGS -> SettingsScreen(
                                state = state,
                                deviceIslandInfo = liveIslandManager.deviceInfo,
                                canPostPromotedLiveUpdates = liveIslandManager.canPostPromotedNotifications(),
                                onSetLiveIslandWindow = viewModel::setLiveIslandWindow,
                                onTestLiveIsland = {
                                    liveIslandManager.showTestCapsule(state.activeAccentColorArgb)
                                    viewModel.showMessage("Posted live ${liveIslandManager.deviceInfo.featureName} preview")
                                },
                                onOpenLiveIslandSettings = {
                                    runCatching {
                                        context.startActivity(liveIslandManager.createPromotionSettingsIntent())
                                    }.onFailure {
                                        viewModel.showMessage("Open App Info → Notifications to allow Live Updates")
                                    }
                                },
                                onSetBackgroundStyle = viewModel::setBackgroundStyle,
                                onSetGradientPreset = viewModel::setGradientPreset,
                                onSetThemePolarity = viewModel::setThemePolarity,
                                onPickWallpaper = {
                                    wallpaperPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearWallpaper = {
                                    runCatching { File(context.filesDir, "custom_wallpaper.jpg").delete() }
                                    viewModel.setCustomWallpaper(null, useLightText = true)
                                },
                                onSetWallpaperDimAlpha = viewModel::setWallpaperDimAlpha,
                                onSetWallpaperUseLightText = viewModel::setWallpaperUseLightText,
                                onSetBlurQuality = viewModel::setBlurQuality,
                                onSet24HourClock = viewModel::setUse24HourClock,
                                onSetDefaultSnooze = viewModel::setDefaultSnoozeMinutes,
                                onSetDefaultDelay = viewModel::setDefaultQuickDelayMinutes,
                                onPreviewAlarmRing = onLaunchTestAlarm,
                                onRequestPermissions = requestPermissions
                            )
                        }
                    }
                }
            }

            // 2. Floating Liquid Glass Next-Up Capsule + Proximity-Merging Navigation Dock
            AnimatedVisibility(
                visible = !editingTemplate.first,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val next = state.nextUpcoming
                    if (next != null) {
                        val minutesUntil = Duration.between(state.now, next.effectiveTime)
                            .toMinutes()
                            .coerceIn(0, 720)
                        val progress = 1f - (minutesUntil / 720f)
                        NextUpMiniBar(
                            nextInstance = next,
                            countdownText = state.formatCountdown(next),
                            countdownProgress = progress,
                            formattedTime = state.formatTime(next.effectiveTime),
                            defaultDelayMinutes = prefs.defaultQuickDelayMinutes,
                            onQuickDelay = {
                                viewModel.delayInstance(
                                    next,
                                    prefs.defaultQuickDelayMinutes,
                                    cascadeTemplate = false
                                )
                            },
                            onOpenDelaySheet = { delaySheetInstance = next }
                        )
                        Spacer(Modifier.height(6.dp))
                    }

                    FloatingGlassNavBar(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onQuickAction = when (selectedTab) {
                            CalarmTab.TEMPLATES -> ({ editingTemplate = true to null })
                            CalarmTab.TODAY -> state.nextUpcoming?.let { nextUp ->
                                { delaySheetInstance = nextUp }
                            }
                            CalarmTab.CALENDAR -> ({ viewModel.selectCalendarDate(LocalDate.now()) })
                            CalarmTab.SETTINGS -> null
                        },
                        quickActionIcon = when (selectedTab) {
                            CalarmTab.TODAY -> Icons.Rounded.MoreTime
                            CalarmTab.CALENDAR -> Icons.Rounded.Today
                            else -> Icons.Rounded.Add
                        },
                        quickActionDescription = when (selectedTab) {
                            CalarmTab.TODAY -> "Delay next alarm"
                            CalarmTab.CALENDAR -> "Jump to today"
                            else -> "New template"
                        }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp, start = 16.dp, end = 16.dp)
            )
        }

        // Modals
        delaySheetInstance?.let { target ->
            DelayOptionsSheet(
                instance = target,
                formattedCurrentTime = state.formatTime(target.effectiveTime),
                onDismiss = { delaySheetInstance = null },
                onApplyDelay = { mins, cascade ->
                    viewModel.delayInstance(target, mins, cascade)
                }
            )
        }

        exportSheetTemplates?.let { toExport ->
            ExportTemplatesSheet(
                templates = toExport,
                onDismiss = { exportSheetTemplates = null },
                onSaveToFile = { fmt ->
                    val content = viewModel.exportTemplatesContent(toExport, fmt)
                    val base = if (toExport.size == 1) {
                        toExport.first().name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    } else {
                        "calarm_templates"
                    }
                    pendingSafExport = fmt to content
                    createDocLauncher.launch("$base.${fmt.extension}")
                },
                onShareFile = { fmt ->
                    val content = viewModel.exportTemplatesContent(toExport, fmt)
                    val base = if (toExport.size == 1) {
                        toExport.first().name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    } else {
                        "calarm_templates"
                    }
                    onShareExportText("$base.${fmt.extension}", fmt.mimeType, content)
                },
                onCopyClipboard = { fmt ->
                    val content = viewModel.exportTemplatesContent(toExport, fmt)
                    onCopyClipboard("Calarm Template (${fmt.name})", content)
                }
            )
        }

        if (showImportSheet) {
            ImportTemplatesSheet(
                onDismiss = { showImportSheet = false },
                onPickFile = {
                    openDocLauncher.launch(arrayOf("application/json", "application/xml", "text/xml", "text/plain", "*/*"))
                },
                onParseRawText = { raw ->
                    viewModel.parseImportContent(raw)
                }
            )
        }

        state.pendingImport?.let { preview ->
            ImportPreviewDialog(
                preview = preview,
                onDismiss = viewModel::dismissImportPreview,
                onConfirm = viewModel::confirmImport
            )
        }
    }
}

/**
 * Copies & downscales the picked wallpaper into app-private storage so it survives reboots,
 * and returns Pair(absolutePath, shouldUseLightText) by estimating average image luminance.
 */
private suspend fun saveWallpaperLocally(context: Context, uri: Uri): Pair<String, Boolean>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 2160) sampleSize *= 2

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val dest = File(context.filesDir, "custom_wallpaper.jpg")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }

            // Sample a small grid to determine average perceptual luminance
            val stepX = (bitmap.width / 12).coerceAtLeast(1)
            val stepY = (bitmap.height / 12).coerceAtLeast(1)
            var lumSum = 0.0
            var count = 0
            for (x in 0 until bitmap.width step stepX) {
                for (y in 0 until bitmap.height step stepY) {
                    val px = bitmap.getPixel(x, y)
                    val r = ((px shr 16) and 0xFF) / 255.0
                    val g = ((px shr 8) and 0xFF) / 255.0
                    val b = (px and 0xFF) / 255.0
                    lumSum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                    count++
                }
            }
            bitmap.recycle()
            val avgLum = if (count > 0) lumSum / count else 0.3
            dest.absolutePath to (avgLum < 0.58)
        }.getOrNull()
    }
