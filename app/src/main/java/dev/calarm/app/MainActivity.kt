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
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.diagnostics.DiagnosticCheckId
import dev.calarm.app.domain.diagnostics.NotificationPermissionRouter
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.PriorityProfileMutationResult
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.transfer.TemplateTransferFormat
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmSoundManager
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.service.AlertVibrationController
import dev.calarm.app.service.AppUpdateManager
import dev.calarm.app.service.LiveIslandManager
import dev.calarm.app.service.ReliabilityDiagnosticsEngine
import dev.calarm.app.ui.CalarmViewModel
import dev.calarm.app.ui.calendar.CalendarScreen
import dev.calarm.app.ui.components.AppUpdateDialog
import dev.calarm.app.ui.components.CalarmNavigationRail
import dev.calarm.app.ui.components.CalarmTab
import dev.calarm.app.ui.components.CalarmWideNavigationRail
import dev.calarm.app.ui.components.CompactLandscapeSideDock
import dev.calarm.app.ui.components.FloatingGlassDock
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.LiquidGlassSnackbar
import dev.calarm.app.ui.components.LocalAlarmSoundManager
import dev.calarm.app.ui.components.LocalHapticMotorCapabilities
import dev.calarm.app.ui.components.NextUpMiniBar
import dev.calarm.app.ui.ringing.AlarmRingingActivity
import dev.calarm.app.ui.settings.SettingsScreen
import dev.calarm.app.ui.templates.TemplateEditorScreen
import dev.calarm.app.ui.templates.TemplatesScreen
import dev.calarm.app.ui.theme.CalarmFormFactor
import dev.calarm.app.ui.theme.CalarmTheme
import dev.calarm.app.ui.theme.DynamicAmbientBackground
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.calarmDefaultSpatialSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import dev.calarm.app.ui.theme.rememberCalarmAdaptiveInfo
import dev.calarm.app.ui.today.DelayOptionsSheet
import dev.calarm.app.ui.today.QuickScheduleSheet
import dev.calarm.app.ui.today.TodayScreen
import dev.calarm.app.ui.transfer.AiTemplatePromptSheet
import dev.calarm.app.ui.transfer.ExportTemplatesSheet
import dev.calarm.app.ui.transfer.ImportPreviewDialog
import dev.calarm.app.ui.transfer.ImportTemplatesSheet
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: CalarmViewModel by viewModels()

    @Inject
    lateinit var liveIslandManager: LiveIslandManager

    @Inject
    lateinit var diagnosticsEngine: ReliabilityDiagnosticsEngine

    @Inject
    lateinit var vibrationController: AlertVibrationController

    @Inject
    lateinit var alarmSoundManager: AlarmSoundManager

    @Inject
    lateinit var updateManager: AppUpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            CalarmRootApp(
                viewModel = viewModel,
                liveIslandManager = liveIslandManager,
                diagnosticsEngine = diagnosticsEngine,
                vibrationController = vibrationController,
                alarmSoundManager = alarmSoundManager,
                updateManager = updateManager,
                onShareExportText = ::shareExportText,
                onSharePlainText = ::sharePlainText,
                onCopyClipboard = ::copyToClipboard
            )
        }
    }

    override fun onStop() {
        super.onStop()
        alarmSoundManager.stopPreview()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemHealth()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        lifecycleScope.launch {
            val result = readImportTextWithLimit(this@MainActivity, uri)
            result.onSuccess { content ->
                viewModel.parseImportContent(content)
            }.onFailure { err ->
                viewModel.showMessage(err.message ?: "Could not read selected file")
            }
        }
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

    private fun sharePlainText(chooserTitle: String, text: String) {
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(shareIntent, chooserTitle))
        }.onFailure {
            viewModel.showMessage("Could not share prompt: ${it.message}")
        }
    }

    private fun copyToClipboard(
        label: String,
        text: String,
        confirmationMessage: String = "Copied template to clipboard"
    ) {
        val cm = getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        viewModel.showMessage(confirmationMessage)
    }
}

@Composable
private fun CalarmRootApp(
    viewModel: CalarmViewModel,
    liveIslandManager: LiveIslandManager,
    diagnosticsEngine: ReliabilityDiagnosticsEngine,
    vibrationController: AlertVibrationController,
    alarmSoundManager: AlarmSoundManager,
    updateManager: AppUpdateManager,
    onShareExportText: (filename: String, mimeType: String, content: String) -> Unit,
    onSharePlainText: (chooserTitle: String, text: String) -> Unit,
    onCopyClipboard: (label: String, text: String, confirmationMessage: String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val adaptive = rememberCalarmAdaptiveInfo()

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activeAlertState by viewModel.activeAlertState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val hazeState = rememberHazeState()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingInstallApkPath by rememberSaveable { mutableStateOf<String?>(null) }
    var canRequestPackageInstalls by remember {
        mutableStateOf(
            if (BuildConfig.ENABLE_SELF_UPDATE) updateManager.canRequestPackageInstalls() else false
        )
    }
    var canPostPromotedLiveUpdates by remember {
        mutableStateOf(liveIslandManager.canPostPromotedNotifications())
    }
    var wideRailExpanded by remember(adaptive.defaultRailExpanded) {
        mutableStateOf(adaptive.defaultRailExpanded)
    }
    val effectiveAdaptive = remember(adaptive, wideRailExpanded) {
        adaptive.copy(isWideRailExpanded = wideRailExpanded)
    }

    var selectedTab by remember { mutableStateOf(CalarmTab.TODAY) }
    var editingTemplate by remember { mutableStateOf<Pair<Boolean, AlarmTemplate?>>(false to null) }
    var previewAccentArgb by remember { mutableStateOf<Long?>(null) }
    var delaySheetInstance by remember { mutableStateOf<ResolvedAlarmInstance?>(null) }
    var quickScheduleDate by remember { mutableStateOf<LocalDate?>(null) }
    var exportSheetTemplates by remember { mutableStateOf<List<AlarmTemplate>?>(null) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showAiPromptSheet by remember { mutableStateOf(false) }
    var todayHeroVisible by remember { mutableStateOf(true) }
    var navBarHeightPx by remember { mutableIntStateOf(0) }
    var miniBarHeightPx by remember { mutableIntStateOf(0) }
    var pendingUndoTemplate by remember { mutableStateOf<AlarmTemplate?>(null) }

    var pendingSafExport by remember { mutableStateOf<Pair<TemplateTransferFormat, String>?>(null) }

    val launchInstallerIfReady: (String) -> Unit = { apkPath ->
        if (BuildConfig.ENABLE_SELF_UPDATE) {
            val file = File(apkPath)
            if (!file.exists()) {
                viewModel.showMessage("Downloaded APK no longer exists. Please download again.")
            } else {
                runCatching { context.startActivity(updateManager.createInstallApkIntent(file)) }
                    .onFailure { viewModel.showMessage("Could not launch installer: ${it.message}") }
            }
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemHealth()
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val activity = context as? ComponentActivity
            val showRationale = activity?.shouldShowRequestPermissionRationale(
                Manifest.permission.POST_NOTIFICATIONS
            ) ?: false
            if (!showRationale) {
                diagnosticsEngine.launchRemediation(
                    context,
                    DiagnosticCheck(
                        id = DiagnosticCheckId.POST_NOTIFICATIONS,
                        title = "Notifications",
                        summary = "Disabled",
                        detail = "Enable notifications in Android settings.",
                        status = dev.calarm.app.domain.diagnostics.DiagnosticCheckStatus.BLOCKING,
                        affectedTiers = emptySet(),
                        actionLabel = "Allow"
                    )
                )
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = readImportTextWithLimit(context, uri)
                result.onSuccess { raw ->
                    viewModel.parseImportContent(raw)
                }.onFailure { err ->
                    viewModel.showMessage(err.message ?: "Could not read selected file")
                }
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

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return@rememberLauncherForActivityResult
        val granted = updateManager.canRequestPackageInstalls()
        canRequestPackageInstalls = granted
        val pendingPath = pendingInstallApkPath
        pendingInstallApkPath = null
        if (pendingPath != null && granted) {
            launchInstallerIfReady(pendingPath)
        }
    }

    LifecycleResumeEffect(pendingInstallApkPath) {
        canPostPromotedLiveUpdates = liveIslandManager.canPostPromotedNotifications()
        if (BuildConfig.ENABLE_SELF_UPDATE) {
            val granted = updateManager.canRequestPackageInstalls()
            canRequestPackageInstalls = granted
            val pendingPath = pendingInstallApkPath
            if (pendingPath != null && granted) {
                pendingInstallApkPath = null
                launchInstallerIfReady(pendingPath)
            }
        }
        onPauseOrDispose { }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab != CalarmTab.SETTINGS) {
            viewModel.stopVibrationPreview()
            alarmSoundManager.stopPreview()
        }
    }

    val handleOpenUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(updateManager.createOpenUrlIntent(url)) }
            .onFailure { viewModel.showMessage("Could not open link in browser") }
    }

    val handleInstallApk: (String) -> Unit = { apkPath ->
        if (BuildConfig.ENABLE_SELF_UPDATE) {
            val file = File(apkPath)
            val granted = updateManager.canRequestPackageInstalls()
            canRequestPackageInstalls = granted
            if (!file.exists()) {
                viewModel.showMessage("Downloaded APK no longer exists. Please download again.")
            } else if (granted) {
                launchInstallerIfReady(apkPath)
            } else {
                pendingInstallApkPath = apkPath
                viewModel.showMessage("Allow Calarm to install updates, then return")
                runCatching {
                    unknownSourcesLauncher.launch(updateManager.createUnknownSourcesIntent(addNewTaskFlag = false))
                }.onFailure {
                    runCatching {
                        context.startActivity(updateManager.createUnknownSourcesIntent(addNewTaskFlag = true))
                    }.onFailure {
                        viewModel.showMessage("Open Settings -> Install unknown apps for Calarm")
                    }
                }
            }
        }
    }

    LaunchedEffect(state.isLoaded) {
        if (BuildConfig.ENABLE_SELF_UPDATE && state.isLoaded) {
            viewModel.maybeAutoCheckForUpdates()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        val undoTarget = pendingUndoTemplate?.takeIf { msg.startsWith("Deleted ") }
        if (undoTarget != null) {
            pendingUndoTemplate = null
        }
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (undoTarget != null) "Undo" else null,
            duration = if (undoTarget != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && undoTarget != null) {
            viewModel.saveTemplate(undoTarget)
        }
        viewModel.clearStatusMessage()
    }

    val handleFixCheck: (DiagnosticCheck) -> Unit = { check ->
        if (check.id == DiagnosticCheckId.POST_NOTIFICATIONS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            val activity = context as? ComponentActivity
            val shouldShowRationale = activity?.shouldShowRequestPermissionRationale(
                Manifest.permission.POST_NOTIFICATIONS
            ) ?: false
            val shouldPrompt = NotificationPermissionRouter.shouldLaunchRuntimePrompt(
                sdkInt = Build.VERSION.SDK_INT,
                permissionGranted = permissionGranted,
                shouldShowRationale = shouldShowRationale,
                hasRequestedBefore = prefs.hasRequestedNotificationPermission
            )
            if (shouldPrompt) {
                viewModel.markNotificationPermissionRequested()
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                diagnosticsEngine.launchRemediation(context, check)
            }
        } else {
            diagnosticsEngine.launchRemediation(context, check)
        }
    }

    val handleOpenActiveAlert: () -> Unit = {
        val activePayload = AlarmRingingService.activeAlarm.value
        if (activePayload != null) {
            val intent = Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                activePayload.writeToIntent(this)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    val handleOpenSafetyNetVerification: (SafetyNetState) -> Unit = { safetyNet ->
        val snapshotPayload = AlarmTriggerPayload.fromJson(safetyNet.payloadSnapshotJson)
            ?: AlarmRingingService.activeAlarm.value
        if (snapshotPayload != null) {
            val intent = Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                snapshotPayload.writeToIntent(this)
            }
            runCatching { context.startActivity(intent) }
        } else {
            viewModel.showMessage("Could not open verification screen")
        }
    }

    val handleDeleteTemplateWithUndo: (AlarmTemplate) -> Unit = { template ->
        pendingUndoTemplate = template
        viewModel.deleteTemplate(template)
    }

    val handlePreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit = { pattern, profile ->
        vibrationController.playOneShot(
            pattern = pattern,
            profile = profile,
            isAlarmUsage = false
        )
    }
    val motorCapabilities = remember(vibrationController) { vibrationController.capabilities }
    val handleRecorderTap: (VariableVibrationProfile) -> Unit = { profile ->
        vibrationController.playRecorderTap(profile = profile)
    }

    val nextUpEmbeddedInRail = adaptive.isExpandedTablet && wideRailExpanded && !editingTemplate.first
    val showNextUpBar = !editingTemplate.first &&
        !nextUpEmbeddedInRail &&
        state.nextUpcoming != null &&
        (selectedTab != CalarmTab.TODAY || !todayHeroVisible)

    val effectiveAccent = Color(previewAccentArgb ?: state.activeAccentColorArgb)

    CalarmTheme(
        accentColor = effectiveAccent,
        blurQuality = prefs.blurQuality,
        backgroundStyle = prefs.backgroundStyle,
        gradientPreset = prefs.gradientPreset,
        themePolarity = prefs.themePolarity,
        wallpaperUseLightText = prefs.wallpaperUseLightText,
        hazeState = hazeState,
        adaptiveInfo = effectiveAdaptive
    ) {
        val isLight = LocalIsLightTheme.current
        val reducedMotion = LocalReducedMotion.current

        SideEffect {
            val window = (context as? ComponentActivity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLight
            controller.isAppearanceLightNavigationBars = isLight
        }

        val sideRailSpaceDp by animateDpAsState(
            targetValue = when {
                editingTemplate.first -> 0.dp
                adaptive.formFactor == CalarmFormFactor.COMPACT_PORTRAIT -> 0.dp
                adaptive.formFactor == CalarmFormFactor.COMPACT_LANDSCAPE -> 78.dp
                adaptive.formFactor == CalarmFormFactor.MEDIUM_TABLET -> 104.dp
                else -> if (wideRailExpanded) 244.dp else 104.dp
            },
            animationSpec = calarmFastSpatialSpec(),
            label = "sideRailSpace"
        )

        val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val dynamicBottomPadding = with(density) {
            val navDp = if (navBarHeightPx > 0) navBarHeightPx.toDp() else 96.dp
            val miniDp = if (miniBarHeightPx > 0) miniBarHeightPx.toDp() else 84.dp
            when {
                editingTemplate.first -> 32.dp
                adaptive.usesNavigationRail -> if (showNextUpBar) {
                    (miniDp + 28.dp + navBarBottomInset).coerceAtLeast(96.dp)
                } else {
                    28.dp + navBarBottomInset
                }
                showNextUpBar -> navDp + miniDp + 22.dp
                else -> navDp + 16.dp
            }
        }

        CompositionLocalProvider(
            LocalBottomChromePadding provides dynamicBottomPadding,
            LocalHapticMotorCapabilities provides motorCapabilities,
            LocalAlarmSoundManager provides alarmSoundManager
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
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

                    val editorSpatialSpec = calarmDefaultSpatialSpec<IntOffset>()
                    val editorFadeSpec = calarmFastEffectsSpec<Float>()
                    AnimatedContent(
                        targetState = editingTemplate,
                        contentKey = { it.first },
                        transitionSpec = {
                            if (reducedMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else if (targetState.first) {
                                (slideInVertically(editorSpatialSpec) { it / 12 } + fadeIn(editorFadeSpec))
                                    .togetherWith(fadeOut(editorFadeSpec))
                            } else {
                                fadeIn(editorFadeSpec)
                                    .togetherWith(slideOutVertically(editorSpatialSpec) { it / 12 } + fadeOut(editorFadeSpec))
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "editorTransition"
                    ) { activeEdit ->
                        if (activeEdit.first) {
                            TemplateEditorScreen(
                                initialTemplate = activeEdit.second,
                                prioritySettings = state.prioritySettings,
                                priorityProfiles = state.priorityProfiles,
                                systemHealth = state.systemHealth,
                                use24HourClock = prefs.use24HourClock,
                                formatHourMinute = state::formatHourMinute,
                                onFixCheck = handleFixCheck,
                                onPreviewVibration = handlePreviewVibration,
                                onRecorderTap = handleRecorderTap,
                                onStopPreviewVibration = viewModel::stopVibrationPreview,
                                onSaveOverridesAsPriorityProfile = { name, baseTier, accentArgb, baseProfile, overrides, linkItemId, onCreated ->
                                    viewModel.saveOverridesAsNewPriorityProfile(
                                        name = name,
                                        baseTier = baseTier,
                                        accentColorArgb = accentArgb,
                                        baseProfile = baseProfile,
                                        overrides = overrides,
                                        linkItemId = linkItemId
                                    ) { result ->
                                        if (result is PriorityProfileMutationResult.Success) {
                                            onCreated(result.profile)
                                        }
                                    }
                                },
                                onAccentPreviewChange = { previewAccentArgb = it },
                                onSave = { tpl ->
                                    previewAccentArgb = null
                                    viewModel.stopVibrationPreview()
                                    alarmSoundManager.stopPreview()
                                    viewModel.saveTemplate(tpl)
                                    editingTemplate = false to null
                                },
                                onBack = {
                                    previewAccentArgb = null
                                    viewModel.stopVibrationPreview()
                                    alarmSoundManager.stopPreview()
                                    editingTemplate = false to null
                                }
                            )
                        } else {
                            val tabFadeSpec = calarmFastEffectsSpec<Float>()
                            val tabSlideSpec = calarmFastSpatialSpec<IntOffset>()
                            val contentViewport: @Composable (Modifier) -> Unit = { contentModifier ->
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            val enterSlide = slideInHorizontally(tabSlideSpec) { width ->
                                                val delta = (width / 22).coerceIn(18, 42)
                                                if (forward) delta else -delta
                                            }
                                            val exitSlide = slideOutHorizontally(tabSlideSpec) { width ->
                                                val delta = (width / 22).coerceIn(18, 42)
                                                if (forward) -delta else delta
                                            }
                                            (enterSlide + fadeIn(tabFadeSpec)) togetherWith (exitSlide + fadeOut(tabFadeSpec))
                                        }
                                    },
                                    modifier = contentModifier,
                                    label = "tabTransition"
                                ) { tab ->
                                    when (tab) {
                                        CalarmTab.TODAY -> TodayScreen(
                                            state = state,
                                            activeAlertState = activeAlertState,
                                            onFixCheck = handleFixCheck,
                                            onOpenActiveAlert = handleOpenActiveAlert,
                                            onDismissActiveAlert = viewModel::dismissActiveAlert,
                                            onOpenSafetyNetVerification = handleOpenSafetyNetVerification,
                                            onMarkCompleted = { viewModel.markInstanceCompleted(it) },
                                            onDelayInstance = viewModel::delayInstance,
                                            onSkipInstance = viewModel::skipInstance,
                                            onRestoreInstance = viewModel::restoreInstance,
                                            onToggleItemEnabled = viewModel::toggleItemEnabled,
                                            onOpenTemplate = { id ->
                                                val tpl = state.templates.firstOrNull { it.id == id }
                                                if (tpl != null) editingTemplate = true to tpl
                                            },
                                            onOpenDelaySheet = { delaySheetInstance = it },
                                            onOpenQuickSchedule = { quickScheduleDate = LocalDate.now() },
                                            onBrowseTemplates = { selectedTab = CalarmTab.TEMPLATES },
                                            onHeroVisibilityChanged = { visible -> todayHeroVisible = visible }
                                        )

                                        CalarmTab.TEMPLATES -> TemplatesScreen(
                                            state = state,
                                            onCreateTemplate = { editingTemplate = true to null },
                                            onEditTemplate = { editingTemplate = true to it },
                                            onToggleTemplate = viewModel::toggleTemplateEnabled,
                                            onDuplicateTemplate = viewModel::duplicateTemplate,
                                            onDeleteTemplate = handleDeleteTemplateWithUndo,
                                            onExportTemplate = { exportSheetTemplates = listOf(it) },
                                            onExportAll = { exportSheetTemplates = state.templates },
                                            onOpenImport = { showImportSheet = true },
                                            onOpenAiPrompt = { showAiPromptSheet = true },
                                            onReorderTemplates = viewModel::updateTemplatePriorityOrder
                                        )

                                        CalarmTab.CALENDAR -> CalendarScreen(
                                            state = state,
                                            onSelectMonth = viewModel::selectCalendarMonth,
                                            onSelectDate = viewModel::selectCalendarDate,
                                            onToggleDatePin = viewModel::toggleDateAssignment,
                                            onQuickScheduleOnDate = { date -> quickScheduleDate = date }
                                        )

                                        CalarmTab.SETTINGS -> SettingsScreen(
                                            state = state,
                                            deviceIslandInfo = liveIslandManager.deviceInfo,
                                            canPostPromotedLiveUpdates = canPostPromotedLiveUpdates,
                                            onFixCheck = handleFixCheck,
                                            onRefreshHealth = viewModel::refreshSystemHealth,
                                            onUpdateTierDefault = { profile -> viewModel.updateTierDefault(profile) },
                                            onPreviewTierAlert = viewModel::triggerTierTestAlert,
                                            onPreviewVibration = handlePreviewVibration,
                                            onRecorderTap = handleRecorderTap,
                                            onSetLiveIslandWindow = viewModel::setLiveIslandWindow,
                                            onTestLiveIsland = {
                                                liveIslandManager.showTestCapsule(state.activeAccentColorArgb)
                                                viewModel.showMessage("Posted live ${liveIslandManager.deviceInfo.featureName} preview")
                                            },
                                            onOpenLiveIslandSettings = {
                                                runCatching {
                                                    context.startActivity(liveIslandManager.createPromotionSettingsIntent())
                                                }.onFailure {
                                                    viewModel.showMessage("Open App Info -> Notifications to allow Live Updates")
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
                                                clearCustomWallpaperFiles(context)
                                                viewModel.setCustomWallpaper(null, useLightText = true)
                                            },
                                            onSetWallpaperDimAlpha = viewModel::setWallpaperDimAlpha,
                                            onSetWallpaperUseLightText = viewModel::setWallpaperUseLightText,
                                            onSetBlurQuality = viewModel::setBlurQuality,
                                            onSet24HourClock = viewModel::setUse24HourClock,
                                            onSetDefaultDelay = viewModel::setDefaultQuickDelayMinutes,
                                            updateState = updateState,
                                            onSetAutoCheckUpdates = viewModel::setAutoCheckUpdates,
                                            onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                            onDownloadUpdate = viewModel::downloadUpdate,
                                            onInstallUpdate = handleInstallApk,
                                            onOpenUpdateDetails = viewModel::openUpdateDialog,
                                            onOpenReleasesPage = { handleOpenUrl(AppUpdateManager.RELEASES_PAGE_URL) },
                                            onRetryUpdateDownload = viewModel::retryUpdateDownload,
                                            onStopVibrationPreview = viewModel::stopVibrationPreview,
                                            onUpdateTierDefaultSilent = { profile ->
                                                viewModel.updateTierDefault(profile, silent = true)
                                            },
                                            onOpenSystemSoundSettings = {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_SOUND_SETTINGS)
                                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }.onFailure {
                                                    viewModel.showMessage("Could not open system sound settings")
                                                }
                                            },
                                            onShowMessage = viewModel::showMessage,
                                            onCreatePriorityProfile = { name, baseTier, accentArgb, onCreated ->
                                                viewModel.createPriorityProfile(
                                                    name = name,
                                                    baseTier = baseTier,
                                                    accentColorArgb = accentArgb
                                                ) { result ->
                                                    if (result is PriorityProfileMutationResult.Success) {
                                                        onCreated(result.profile)
                                                    }
                                                }
                                            },
                                            onDuplicatePriorityProfile = { profileId, onCreated ->
                                                viewModel.duplicatePriorityProfile(profileId) { result ->
                                                    if (result is PriorityProfileMutationResult.Success) {
                                                        onCreated(result.profile)
                                                    }
                                                }
                                            },
                                            onRenamePriorityProfile = { profileId, newName ->
                                                viewModel.renamePriorityProfile(profileId, newName)
                                            },
                                            onReorderPriorityProfiles = viewModel::reorderPriorityProfiles,
                                            onUpdatePriorityProfile = { profile, applyAll, silent ->
                                                viewModel.updatePriorityProfile(
                                                    profile = profile,
                                                    applyToExistingLinked = applyAll,
                                                    silent = silent
                                                )
                                            },
                                            onDeletePriorityProfile = { profileId, mode ->
                                                viewModel.deletePriorityProfile(profileId, mode)
                                            },
                                            onResetBuiltInProfile = viewModel::resetBuiltInProfile,
                                            onResetAllBuiltInProfiles = viewModel::resetAllBuiltInProfiles
                                        )
                                    }
                                }
                            }

                            if (adaptive.usesNavigationRail) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Spacer(Modifier.width(sideRailSpaceDp))
                                    contentViewport(Modifier.weight(1f))
                                }
                            } else {
                                contentViewport(Modifier.fillMaxSize())
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !editingTemplate.first && adaptive.usesNavigationRail,
                    enter = if (reducedMotion) EnterTransition.None else slideInHorizontally(calarmDefaultSpatialSpec()) { -it } + fadeIn(calarmFastEffectsSpec()),
                    exit = if (reducedMotion) ExitTransition.None else slideOutHorizontally(calarmFastSpatialSpec()) { -it } + fadeOut(calarmFastEffectsSpec()),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    when (adaptive.formFactor) {
                        CalarmFormFactor.COMPACT_LANDSCAPE -> {
                            CompactLandscapeSideDock(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it }
                            )
                        }

                        CalarmFormFactor.MEDIUM_TABLET -> {
                            CalarmNavigationRail(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it }
                            )
                        }

                        CalarmFormFactor.EXPANDED_TABLET -> {
                            val railNextUpcoming = state.nextUpcoming
                            CalarmWideNavigationRail(
                                selectedTab = selectedTab,
                                expanded = wideRailExpanded,
                                onToggleExpanded = { wideRailExpanded = !wideRailExpanded },
                                onSelectTab = { selectedTab = it },
                                footerContent = if (railNextUpcoming != null) {
                                    {
                                        val minutesUntil = state.minutesUntil(railNextUpcoming).coerceIn(0L, 720L)
                                        val progress = 1f - (minutesUntil / 720f)
                                        NextUpMiniBar(
                                            nextInstance = railNextUpcoming,
                                            countdownText = state.formatCountdown(railNextUpcoming),
                                            countdownProgress = progress,
                                            formattedTime = state.formatTime(railNextUpcoming.effectiveTime),
                                            defaultDelayMinutes = prefs.defaultQuickDelayMinutes,
                                            onQuickDelay = {
                                                viewModel.delayInstance(
                                                    railNextUpcoming,
                                                    prefs.defaultQuickDelayMinutes,
                                                    cascadeTemplate = false
                                                )
                                            },
                                            onOpenDelaySheet = { delaySheetInstance = railNextUpcoming },
                                            compact = true,
                                            surfaceRole = GlassSurfaceRole.CARD
                                        )
                                    }
                                } else {
                                    null
                                }
                            )
                        }

                        CalarmFormFactor.COMPACT_PORTRAIT -> Unit
                    }
                }

                AnimatedVisibility(
                    visible = !editingTemplate.first && (adaptive.isCompactPortrait || showNextUpBar),
                    enter = if (reducedMotion) EnterTransition.None else slideInVertically(calarmFastSpatialSpec()) { it } + fadeIn(calarmFastEffectsSpec()),
                    exit = if (reducedMotion) ExitTransition.None else slideOutVertically(calarmFastSpatialSpec()) { it } + fadeOut(calarmFastEffectsSpec()),
                    modifier = Modifier
                        .align(
                            if (adaptive.isCompactLandscape) Alignment.BottomEnd else Alignment.BottomCenter
                        )
                        .then(
                            when (adaptive.formFactor) {
                                CalarmFormFactor.COMPACT_PORTRAIT -> Modifier.fillMaxWidth()
                                CalarmFormFactor.COMPACT_LANDSCAPE -> Modifier
                                    .padding(end = 16.dp, bottom = 10.dp)
                                    .widthIn(max = 360.dp)
                                    .navigationBarsPadding()
                                CalarmFormFactor.MEDIUM_TABLET,
                                CalarmFormFactor.EXPANDED_TABLET -> Modifier
                                    .padding(start = sideRailSpaceDp, bottom = 12.dp)
                                    .widthIn(max = 520.dp)
                                    .navigationBarsPadding()
                            }
                        )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = showNextUpBar,
                            enter = if (reducedMotion) EnterTransition.None else slideInVertically(calarmFastSpatialSpec()) { it } + fadeIn(calarmFastEffectsSpec()),
                            exit = if (reducedMotion) ExitTransition.None else slideOutVertically(calarmFastSpatialSpec()) { it } + fadeOut(calarmFastEffectsSpec())
                        ) {
                            val next = state.nextUpcoming
                            if (next != null) {
                                val minutesUntil = state.minutesUntil(next).coerceIn(0L, 720L)
                                val progress = 1f - (minutesUntil / 720f)
                                Column {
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
                                        onOpenDelaySheet = { delaySheetInstance = next },
                                        compact = adaptive.isCompactLandscape,
                                        modifier = Modifier.onSizeChanged { size ->
                                            if (size.height > 0 && size.height != miniBarHeightPx) {
                                                miniBarHeightPx = size.height
                                            }
                                        }
                                    )
                                    if (adaptive.isCompactPortrait) {
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                            }
                        }

                        if (adaptive.isCompactPortrait) {
                            FloatingGlassDock(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                                modifier = Modifier.onSizeChanged { size ->
                                    if (size.height > 0 && size.height != navBarHeightPx) {
                                        navBarHeightPx = size.height
                                    }
                                }
                            )
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                        .widthIn(max = 520.dp)
                ) { data ->
                    LiquidGlassSnackbar(snackbarData = data)
                }
            }
        }

        quickScheduleDate?.let { initialDate ->
            QuickScheduleSheet(
                state = state,
                initialDate = initialDate,
                onDismiss = {
                    viewModel.stopVibrationPreview()
                    alarmSoundManager.stopPreview()
                    quickScheduleDate = null
                },
                onFixPermission = handleFixCheck,
                onPreviewVibration = handlePreviewVibration,
                onRecorderTap = handleRecorderTap,
                onStopPreviewVibration = viewModel::stopVibrationPreview,
                onSaveOverridesAsPriorityProfile = { name, baseTier, accentArgb, baseProfile, overrides, onCreated ->
                    viewModel.saveOverridesAsNewPriorityProfile(
                        name = name,
                        baseTier = baseTier,
                        accentColorArgb = accentArgb,
                        baseProfile = baseProfile,
                        overrides = overrides
                    ) { result ->
                        if (result is PriorityProfileMutationResult.Success) {
                            onCreated(result.profile)
                        }
                    }
                },
                onCreate = { title, h, m, tier, targetDate, tplId, note, useGlobal, overrides, alertMode, vib, snooze, ringtoneUri, ringtoneTitle, profileId ->
                    viewModel.createQuickSchedule(
                        title = title,
                        hour = h,
                        minute = m,
                        priorityTier = tier,
                        targetDate = targetDate,
                        targetTemplateId = tplId,
                        note = note,
                        useGlobalTierDefaults = useGlobal,
                        overrides = overrides,
                        alertMode = alertMode,
                        vibrationPattern = vib,
                        snoozeDurationMin = snooze,
                        ringtoneUri = ringtoneUri,
                        ringtoneTitle = ringtoneTitle,
                        priorityProfileId = profileId
                    )
                }
            )
        }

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
                onSaveToFile = { fmt, includeDefaults ->
                    val content = viewModel.exportTemplatesContent(toExport, fmt, includeDefaults)
                    val base = if (toExport.size == 1) {
                        toExport.first().name.lowercase()
                            .replace(Regex("[^a-z0-9]+"), "_")
                            .trim('_')
                            .ifBlank { "calarm_template" }
                    } else {
                        "calarm_templates"
                    }
                    pendingSafExport = fmt to content
                    createDocLauncher.launch("$base.${fmt.extension}")
                },
                onShareFile = { fmt, includeDefaults ->
                    val content = viewModel.exportTemplatesContent(toExport, fmt, includeDefaults)
                    val base = if (toExport.size == 1) {
                        toExport.first().name.lowercase()
                            .replace(Regex("[^a-z0-9]+"), "_")
                            .trim('_')
                            .ifBlank { "calarm_template" }
                    } else {
                        "calarm_templates"
                    }
                    onShareExportText("$base.${fmt.extension}", fmt.mimeType, content)
                },
                onCopyClipboard = { fmt, includeDefaults ->
                    val content = viewModel.exportTemplatesContent(toExport, fmt, includeDefaults)
                    onCopyClipboard("Calarm Template (${fmt.name})", content, "Copied template to clipboard")
                }
            )
        }

        if (showImportSheet) {
            ImportTemplatesSheet(
                onDismiss = { showImportSheet = false },
                onPickFile = {
                    openDocLauncher.launch(arrayOf("application/json", "application/xml", "text/xml", "text/plain", "*/*"))
                },
                onOpenAiPrompt = { showAiPromptSheet = true },
                onParseRawText = { raw ->
                    viewModel.parseImportContent(raw)
                }
            )
        }

        if (showAiPromptSheet) {
            AiTemplatePromptSheet(
                onDismiss = { showAiPromptSheet = false },
                onCopyPrompt = { fmt, prompt ->
                    onCopyClipboard(
                        "Calarm AI Prompt (${fmt.name})",
                        prompt,
                        "Copied AI prompt (${fmt.name}) — paste it into any AI"
                    )
                },
                onSharePrompt = { fmt, prompt ->
                    onSharePlainText("Send Calarm ${fmt.name} Prompt to AI", prompt)
                },
                onOpenImport = { showImportSheet = true }
            )
        }

        state.pendingImport?.let { preview ->
            ImportPreviewDialog(
                preview = preview,
                onDismiss = viewModel::dismissImportPreview,
                onConfirm = { strategy, applyDefaults ->
                    viewModel.confirmImport(strategy, applyDefaults)
                }
            )
        }

        if (BuildConfig.ENABLE_SELF_UPDATE && showUpdateDialog) {
            AppUpdateDialog(
                updateState = updateState,
                onDownload = viewModel::downloadUpdate,
                onCancelDownload = {
                    pendingInstallApkPath = null
                    viewModel.cancelUpdateDownload()
                },
                onInstallApk = handleInstallApk,
                onOpenReleasePage = handleOpenUrl,
                onSkipVersion = viewModel::skipUpdateVersion,
                onDismiss = {
                    pendingInstallApkPath = null
                    viewModel.dismissUpdateDialog()
                },
                onRetryDownload = { viewModel.retryUpdateDownload() },
                canRequestPackageInstalls = canRequestPackageInstalls
            )
        }
    }
}

private const val MAX_IMPORT_FILE_BYTES = 5 * 1024 * 1024

private suspend fun readImportTextWithLimit(
    context: Context,
    uri: Uri,
    maxBytes: Int = MAX_IMPORT_FILE_BYTES
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val stream = context.contentResolver.openInputStream(uri)
            ?: error("Could not read selected file")
        stream.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    error("Import file exceeds 5 MB limit")
                }
                output.write(buffer, 0, read)
            }
            output.toString(Charsets.UTF_8.name())
        }
    }
}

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

            val dest = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            clearCustomWallpaperFiles(context, keepFileName = dest.name)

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
                    lumSum += 0.2126 * r + 0.7152 * g + 0.722 * b
                    count++
                }
            }
            bitmap.recycle()
            val avgLum = if (count > 0) lumSum / count else 0.3
            dest.absolutePath to (avgLum < 0.58)
        }.getOrNull()
    }

private fun clearCustomWallpaperFiles(context: Context, keepFileName: String? = null) {
    runCatching {
        context.filesDir.listFiles { file ->
            file.isFile &&
                file.name.startsWith("custom_wallpaper") &&
                file.name.endsWith(".jpg") &&
                file.name != keepFileName
        }?.forEach { stale ->
            runCatching { stale.delete() }
        }
    }
}
