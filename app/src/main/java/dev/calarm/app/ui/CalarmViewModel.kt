package dev.calarm.app.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.BuildConfig
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.domain.diagnostics.SystemHealthSnapshot
import dev.calarm.app.domain.model.ActiveAlertState
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.ThemePolarity
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.domain.transfer.ImportConflictStrategy
import dev.calarm.app.domain.transfer.ImportPreview
import dev.calarm.app.domain.transfer.TemplateTransferCodec
import dev.calarm.app.domain.transfer.TemplateTransferFormat
import dev.calarm.app.domain.update.AppReleaseInfo
import dev.calarm.app.domain.update.AppUpdateState
import dev.calarm.app.domain.update.AppVersionComparator
import dev.calarm.app.service.AlarmReceiver
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.service.AlertVibrationController
import dev.calarm.app.service.ApkDownloadEvent
import dev.calarm.app.service.AppUpdateManager
import dev.calarm.app.service.NotificationHelper
import dev.calarm.app.service.ReliabilityDiagnosticsEngine
import dev.calarm.app.ui.ringing.AlarmRingingActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

data class CalarmUiState(
    val isLoaded: Boolean = false,
    val now: LocalDateTime = LocalDateTime.now(),
    val templates: List<AlarmTemplate> = emptyList(),
    val overrides: List<InstanceOverride> = emptyList(),
    val todayTemplates: List<AlarmTemplate> = emptyList(),
    val todayInstances: List<ResolvedAlarmInstance> = emptyList(),
    val nextUpcoming: ResolvedAlarmInstance? = null,
    val selectedCalendarMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val selectedDateTemplates: List<AlarmTemplate> = emptyList(),
    val selectedDateInstances: List<ResolvedAlarmInstance> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val prioritySettings: PrioritySettings = PrioritySettings(),
    val systemHealth: SystemHealthSnapshot = SystemHealthSnapshot(),
    val activeSafetyNets: List<SafetyNetState> = emptyList(),
    val pendingImport: ImportPreview? = null,
    val statusMessage: String? = null
) {
    val activeAccentColorArgb: Long
        get() = if (preferences.dynamicTemplateAmbient) {
            nextUpcoming?.template?.accentColorArgb
                ?: todayTemplates.firstOrNull()?.accentColorArgb
                ?: 0xFF6B8AFF
        } else {
            0xFF6B8AFF
        }

    fun formatTime(dt: LocalDateTime): String =
        dt.format(if (preferences.use24HourClock) FMT_24H else FMT_12H)

    fun formatHourMinute(hour: Int, minute: Int): String {
        val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return time.format(if (preferences.use24HourClock) FMT_24H else FMT_12H)
    }

    fun formatAlertTime(rawTime: String): String {
        val parsed = runCatching { LocalTime.parse(rawTime, FMT_24H) }.getOrNull()
            ?: return rawTime
        return parsed.format(if (preferences.use24HourClock) FMT_24H else FMT_12H)
    }

    fun formatCountdown(target: ResolvedAlarmInstance): String {
        val duration = Duration.between(now, target.effectiveTime)
        val totalMin = duration.toMinutes().coerceAtLeast(0)
        val days = totalMin / (60 * 24)
        val hours = (totalMin % (60 * 24)) / 60
        val mins = totalMin % 60
        return when {
            totalMin < 1 -> "in <1m"
            days > 0 -> "in ${days}d ${hours}h"
            hours > 0 -> "in ${hours}h ${mins}m"
            else -> "in ${mins}m"
        }
    }

    companion object {
        internal val FMT_24H: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        internal val FMT_12H: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
    }
}

@HiltViewModel
class CalarmViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: CalarmRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val diagnosticsEngine: ReliabilityDiagnosticsEngine,
    private val notificationHelper: NotificationHelper,
    private val vibrationController: AlertVibrationController,
    private val updateManager: AppUpdateManager
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val pendingImport = MutableStateFlow<ImportPreview?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val systemHealth = MutableStateFlow(SystemHealthSnapshot())
    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    private val _showUpdateDialog = MutableStateFlow(false)
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var healthRefreshJob: Job? = null
    private var silentRescheduleJob: Job? = null
    private var hasAttemptedAutoCheck = false

    val activeAlertState: StateFlow<ActiveAlertState?> = AlarmRingingService.activeAlertState
    val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    init {
        refreshSystemHealth()
    }

    private val clockTicker = flow {
        while (true) {
            val now = LocalDateTime.now().withSecond(0).withNano(0)
            emit(now)
            val current = LocalTime.now()
            val millisToNextMinute = ((60L - current.second) * 1_000L - current.nano / 1_000_000L + 50L)
                .coerceIn(500L, 60_100L)
            delay(millisToNextMinute)
        }
    }

    private val prioritySettingsFlow = prefsRepo.preferences
        .map { it.prioritySettings }
        .distinctUntilChanged()

    private data class CoreResolvedState(
        val now: LocalDateTime,
        val templates: List<AlarmTemplate>,
        val overrides: List<InstanceOverride>,
        val todayTemplates: List<AlarmTemplate>,
        val todayInstances: List<ResolvedAlarmInstance>,
        val nextUpcoming: ResolvedAlarmInstance?,
        val activeSafetyNets: List<SafetyNetState>
    )

    private val coreResolved = combine(
        clockTicker,
        repository.templates,
        repository.overrides,
        prioritySettingsFlow,
        repository.safetyNets
    ) { now, templates, overrides, prioritySettings, safetyNets ->
        val today = now.toLocalDate()
        val todayTemplates = ScheduleResolver.templatesActiveOn(today, templates)
        val todayInstances = ScheduleResolver.resolveForDate(
            date = today,
            templates = templates,
            overrides = overrides,
            prioritySettings = prioritySettings,
            includeDisabled = true
        )
        val nextUpcoming = ScheduleResolver.findNextUpcoming(
            now = now,
            templates = templates,
            overrides = overrides,
            prioritySettings = prioritySettings
        )
        val activeSafetyNets = safetyNets.filter { it.isActiveIncident }

        CoreResolvedState(
            now = now,
            templates = templates,
            overrides = overrides,
            todayTemplates = todayTemplates,
            todayInstances = todayInstances,
            nextUpcoming = nextUpcoming,
            activeSafetyNets = activeSafetyNets
        )
    }.flowOn(Dispatchers.Default)

    private data class SelectedDateResolved(
        val date: LocalDate,
        val templates: List<AlarmTemplate>,
        val instances: List<ResolvedAlarmInstance>
    )

    private val selectedDateResolved = combine(
        selectedDate,
        repository.templates,
        repository.overrides,
        prioritySettingsFlow
    ) { date, templates, overrides, prioritySettings ->
        val selTemplates = ScheduleResolver.templatesActiveOn(date, templates)
        val selInstances = ScheduleResolver.resolveForDate(
            date = date,
            templates = templates,
            overrides = overrides,
            prioritySettings = prioritySettings,
            includeDisabled = true
        )
        SelectedDateResolved(date, selTemplates, selInstances)
    }.flowOn(Dispatchers.Default)

    private data class UiOverlayInputs(
        val month: YearMonth,
        val importPreview: ImportPreview?,
        val message: String?,
        val health: SystemHealthSnapshot
    )

    private val uiOverlayInputs = combine(
        selectedMonth,
        pendingImport,
        statusMessage,
        systemHealth
    ) { month, importPreview, message, health ->
        UiOverlayInputs(month, importPreview, message, health)
    }

    val uiState: StateFlow<CalarmUiState> = combine(
        coreResolved,
        selectedDateResolved,
        prefsRepo.preferences,
        uiOverlayInputs
    ) { core, selected, prefs, overlay ->
        CalarmUiState(
            isLoaded = true,
            now = core.now,
            templates = core.templates,
            overrides = core.overrides,
            todayTemplates = core.todayTemplates,
            todayInstances = core.todayInstances,
            nextUpcoming = core.nextUpcoming,
            selectedCalendarMonth = overlay.month,
            selectedCalendarDate = selected.date,
            selectedDateTemplates = selected.templates,
            selectedDateInstances = selected.instances,
            preferences = prefs,
            prioritySettings = prefs.prioritySettings,
            systemHealth = overlay.health,
            activeSafetyNets = core.activeSafetyNets,
            pendingImport = overlay.importPreview,
            statusMessage = overlay.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalarmUiState(
            isLoaded = false,
            systemHealth = systemHealth.value
        )
    )

    fun refreshSystemHealth(syncChannels: Boolean = true) {
        healthRefreshJob?.cancel()
        healthRefreshJob = viewModelScope.launch(Dispatchers.Default) {
            if (syncChannels) {
                notificationHelper.ensureChannels()
            }
            systemHealth.value = diagnosticsEngine.evaluate()
        }
    }

    fun stopVibrationPreview() {
        vibrationController.cancelOneShotPreview()
    }

    fun updatePrioritySettings(settings: PrioritySettings) = viewModelScope.launch {
        repository.updatePrioritySettings(settings)
        showMessage("Updated priority defaults")
    }

    fun updateTierDefault(profile: TierDefaultProfile, silent: Boolean = false) = viewModelScope.launch {
        if (silent) {
            prefsRepo.updateTierDefault(profile)
            silentRescheduleJob?.cancel()
            silentRescheduleJob = viewModelScope.launch(Dispatchers.IO) {
                delay(350L)
                repository.rescheduleAll()
            }
        } else {
            silentRescheduleJob?.cancel()
            repository.updateTierDefault(profile)
            showMessage("Saved ${profile.tier.displayName} defaults")
        }
    }

    fun createQuickSchedule(
        title: String,
        hour: Int,
        minute: Int,
        priorityTier: PriorityTier,
        targetDate: LocalDate = LocalDate.now(),
        targetTemplateId: String? = null,
        note: String = "",
        useGlobalTierDefaults: Boolean = true,
        overrides: ItemPriorityOverrides? = null,
        alertMode: AlertMode? = null,
        vibrationPattern: VibrationPattern? = null,
        snoozeDurationMin: Int? = null,
        ringtoneUri: String? = null,
        ringtoneTitle: String? = null
    ) = viewModelScope.launch {
        val created = repository.createQuickSchedule(
            title = title,
            hour = hour,
            minute = minute,
            priorityTier = priorityTier,
            targetDate = targetDate,
            targetTemplateId = targetTemplateId,
            note = note,
            useGlobalTierDefaults = useGlobalTierDefaults,
            overrides = overrides,
            alertMode = alertMode,
            vibrationPattern = vibrationPattern,
            snoozeDurationMin = snoozeDurationMin,
            ringtoneUri = ringtoneUri,
            ringtoneTitle = ringtoneTitle
        )
        showMessage("Scheduled \"${created.title}\" (${priorityTier.displayName})")
    }

    fun confirmSafetyNetInstance(
        instanceKey: String,
        confirmationAction: String = SafetyNetStateMachine.ACTION_IM_ON_IT,
        markCompleted: Boolean = false
    ) = viewModelScope.launch {
        AlarmRingingService.stopIfMatching(appContext, instanceKey)
        repository.confirmSafetyNetInstance(
            instanceKey = instanceKey,
            confirmationAction = confirmationAction,
            markCompleted = markCompleted
        )
        showMessage("Confirmed — Safety Net disarmed")
    }

    fun dismissActiveAlert(activeAlert: ActiveAlertState) = viewModelScope.launch {
        if (activeAlert.tier == PriorityTier.VERY_HIGH || !activeAlert.policy.allowDirectNotificationDismiss) {
            return@launch
        }
        AlarmRingingService.stopIfMatching(appContext, activeAlert.instanceKey)
        notificationHelper.cancelNotification(activeAlert.requestCode)
        if (activeAlert.templateId != AlarmReceiver.PREVIEW_TEMPLATE_ID) {
            repository.rescheduleAll()
        }
        showMessage(
            if (activeAlert.tier == PriorityTier.MEDIUM) "Vibration turned off" else "Alert dismissed"
        )
    }

    fun markInstanceCompleted(instance: ResolvedAlarmInstance) =
        markInstanceCompleted(instance.item.id, instance.scheduledDate)

    fun markInstanceCompleted(itemId: String, date: LocalDate) = viewModelScope.launch {
        repository.markInstanceCompleted(itemId, date)
        showMessage("Marked completed")
    }

    fun triggerTierTestAlert(tier: PriorityTier) {
        val current = uiState.value
        val formatter = if (current.preferences.use24HourClock) CalarmUiState.FMT_24H else CalarmUiState.FMT_12H
        val formattedTime = LocalTime.now().format(formatter)
        val payload = AlarmTriggerPayload.fromTierPreview(
            tier = tier,
            accentColorArgb = current.activeAccentColorArgb,
            prioritySettings = current.prioritySettings,
            formattedTime = formattedTime
        )

        if (tier == PriorityTier.LOW) {
            notificationHelper.postLowPriorityNotification(payload)
            val resolved = payload.resolvedPolicy
            if (resolved.alertMode != AlertMode.SOUND_ONLY) {
                vibrationController.playOneShot(
                    pattern = resolved.vibrationPattern,
                    profile = resolved.vibrationProfile,
                    isAlarmUsage = false
                )
            }
            showMessage("Posted Low Priority test notification")
            return
        }

        val serviceIntent = Intent(appContext, AlarmRingingService::class.java).apply {
            payload.writeToIntent(this)
        }
        val started = runCatching {
            ContextCompat.startForegroundService(appContext, serviceIntent)
            true
        }.getOrDefault(false)

        if (!started) {
            notificationHelper.postFallbackRingingNotification(payload)
            showMessage("Foreground service restricted — posted notification preview")
            return
        }

        val uiIntent = Intent(appContext, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            payload.writeToIntent(this)
        }
        runCatching { appContext.startActivity(uiIntent) }
    }

    fun saveTemplate(template: AlarmTemplate) = viewModelScope.launch {
        repository.saveTemplate(template)
        showMessage("Saved \"${template.name}\"")
    }

    fun deleteTemplate(template: AlarmTemplate) = viewModelScope.launch {
        repository.deleteTemplate(template.id)
        showMessage("Deleted \"${template.name}\"")
    }

    fun duplicateTemplate(template: AlarmTemplate) = viewModelScope.launch {
        val newId = UUID.randomUUID().toString()
        val copy = template.copy(
            id = newId,
            name = "${template.name} (Copy)",
            items = template.items.map { it.copy(id = UUID.randomUUID().toString(), templateId = newId) },
            createdAtEpochMs = System.currentTimeMillis(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        repository.saveTemplate(copy)
        showMessage("Duplicated \"${template.name}\"")
    }

    fun toggleTemplateEnabled(id: String, enabled: Boolean) = viewModelScope.launch {
        repository.setTemplateEnabled(id, enabled)
    }

    fun toggleItemEnabled(itemId: String, enabled: Boolean) = viewModelScope.launch {
        repository.setItemEnabled(itemId, enabled)
    }

    fun saveItem(item: TemplateItem) = viewModelScope.launch {
        repository.saveItem(item)
    }

    fun deleteItem(itemId: String) = viewModelScope.launch {
        repository.deleteItem(itemId)
    }

    fun delayInstance(
        instance: ResolvedAlarmInstance,
        minutes: Int,
        cascadeTemplate: Boolean = false
    ) = viewModelScope.launch {
        repository.delayInstance(instance, minutes, cascadeTemplate)
        val suffix = if (cascadeTemplate) " (template shifted)" else ""
        showMessage("Delayed \"${instance.item.title}\" by +${minutes}m$suffix")
    }

    fun skipInstance(instance: ResolvedAlarmInstance) = viewModelScope.launch {
        repository.skipOccurrence(instance.item.id, instance.scheduledDate)
        showMessage("Skipped \"${instance.item.title}\" for ${instance.scheduledDate}")
    }

    fun restoreInstance(instance: ResolvedAlarmInstance) = viewModelScope.launch {
        repository.clearOverride(instance.item.id, instance.scheduledDate)
        showMessage("Restored \"${instance.item.title}\"")
    }

    fun selectCalendarMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    fun selectCalendarDate(date: LocalDate) {
        selectedDate.value = date
        selectedMonth.value = YearMonth.from(date)
    }

    fun toggleDateAssignment(templateId: String, date: LocalDate, assign: Boolean) = viewModelScope.launch {
        repository.assignTemplateToDate(templateId, date, assign)
        showMessage(if (assign) "Assigned template to $date" else "Removed override for $date")
    }

    fun exportTemplatesContent(
        templates: List<AlarmTemplate>,
        format: TemplateTransferFormat,
        includePriorityDefaults: Boolean = false
    ): String = TemplateTransferCodec.export(
        templates = templates,
        format = format,
        priorityDefaults = if (includePriorityDefaults) uiState.value.prioritySettings else null
    )

    fun parseImportContent(raw: String, hintFormat: TemplateTransferFormat? = null) {
        runCatching {
            TemplateTransferCodec.parse(raw, hintFormat)
        }.onSuccess { preview ->
            pendingImport.value = preview
        }.onFailure { err ->
            showMessage("Import failed: ${err.message ?: "Invalid file"}")
        }
    }

    fun confirmImport(
        strategy: ImportConflictStrategy,
        applyPriorityDefaults: Boolean = true
    ) = viewModelScope.launch {
        val preview = pendingImport.value ?: return@launch
        val importedDefaults = if (applyPriorityDefaults) preview.priorityDefaults else null
        if (importedDefaults != null) {
            repository.updatePrioritySettings(importedDefaults)
        }
        val count = repository.importTemplates(preview.templates, strategy)
        pendingImport.value = null
        val suffix = if (importedDefaults != null) " + priority defaults" else ""
        showMessage("Imported $count template${if (count == 1) "" else "s"} (${preview.format.name})$suffix")
    }

    fun dismissImportPreview() {
        pendingImport.value = null
    }

    fun setBlurQuality(quality: BlurQuality) = viewModelScope.launch {
        prefsRepo.setBlurQuality(quality)
    }

    fun setBackgroundStyle(style: BackgroundStyle) = viewModelScope.launch {
        prefsRepo.setBackgroundStyle(style)
    }

    fun setGradientPreset(preset: GradientPreset) = viewModelScope.launch {
        prefsRepo.setGradientPreset(preset)
    }

    fun setThemePolarity(polarity: ThemePolarity) = viewModelScope.launch {
        prefsRepo.setThemePolarity(polarity)
    }

    fun setCustomWallpaper(path: String?, useLightText: Boolean) = viewModelScope.launch {
        prefsRepo.setCustomWallpaper(path, useLightText)
        if (path != null) {
            showMessage("Custom wallpaper applied")
        } else {
            showMessage("Custom wallpaper cleared")
        }
    }

    fun setWallpaperDimAlpha(alpha: Float) = viewModelScope.launch {
        prefsRepo.setWallpaperDimAlpha(alpha)
    }

    fun setWallpaperUseLightText(useLightText: Boolean) = viewModelScope.launch {
        prefsRepo.setWallpaperUseLightText(useLightText)
    }

    fun setUse24HourClock(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setUse24HourClock(enabled)
    }

    fun setDefaultSnoozeMinutes(minutes: Int) = viewModelScope.launch {
        val safe = minutes.coerceIn(1, 60)
        prefsRepo.setDefaultSnoozeMinutes(safe)
        val current = uiState.value.prioritySettings
        repository.updatePrioritySettings(
            current.copy(
                low = current.low.copy(snoozeDurationMin = safe),
                medium = current.medium.copy(snoozeDurationMin = safe),
                high = current.high.copy(snoozeDurationMin = safe),
                veryHigh = current.veryHigh.copy(snoozeDurationMin = safe)
            )
        )
    }

    fun setDefaultQuickDelayMinutes(minutes: Int) = viewModelScope.launch {
        prefsRepo.setDefaultQuickDelayMinutes(minutes)
        repository.rescheduleAll()
    }

    fun setLiveIslandWindow(window: LiveIslandWindow) = viewModelScope.launch {
        prefsRepo.setLiveIslandWindow(window)
        repository.rescheduleAll()
    }

    fun setDynamicTemplateAmbient(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setDynamicTemplateAmbient(enabled)
    }

    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAutoCheckUpdates(enabled)
    }

    fun maybeAutoCheckForUpdates() {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (hasAttemptedAutoCheck) return
        val prefs = uiState.value.preferences
        if (!prefs.autoCheckUpdates) return
        val elapsed = System.currentTimeMillis() - prefs.lastUpdateCheckEpochMs
        if (prefs.lastUpdateCheckEpochMs > 0L && elapsed < AppUpdateManager.AUTO_CHECK_INTERVAL_MS) {
            return
        }
        hasAttemptedAutoCheck = true
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        val current = _updateState.value
        if (updateCheckJob?.isActive == true || current is AppUpdateState.Checking || current is AppUpdateState.Downloading) return

        updateCheckJob = viewModelScope.launch {
            if (manual) {
                _updateState.value = AppUpdateState.Checking
            }
            val result = updateManager.checkForUpdate()
            result.onSuccess { outcome ->
                prefsRepo.setLastUpdateCheckEpochMs(outcome.checkedAtEpochMs)
                val latest = outcome.latestRelease
                if (outcome.isUpdateAvailable && latest != null) {
                    _updateState.value = AppUpdateState.UpdateAvailable(
                        currentVersion = outcome.currentVersion,
                        release = latest
                    )
                    val dismissedTag = uiState.value.preferences.dismissedUpdateTag
                    if (manual || !latest.tagName.equals(dismissedTag, ignoreCase = true)) {
                        _showUpdateDialog.value = true
                    }
                } else {
                    _updateState.value = AppUpdateState.UpToDate(
                        currentVersion = outcome.currentVersion,
                        latestRelease = latest,
                        checkedAtEpochMs = outcome.checkedAtEpochMs
                    )
                    if (manual) {
                        val cleanVer = AppVersionComparator.normalize(outcome.currentVersion)
                        showMessage("Calarm v$cleanVer is up to date")
                    }
                }
            }.onFailure { err ->
                if (manual) {
                    val detail = updateManager.friendlyErrorMessage(err)
                    _updateState.value = AppUpdateState.Error(message = detail, release = null)
                    showMessage("Update check failed: $detail")
                }
            }
        }
    }

    fun downloadUpdate(release: AppReleaseInfo) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        updateDownloadJob?.cancel()
        _showUpdateDialog.value = true
        _updateState.value = AppUpdateState.Downloading(
            release = release,
            progress = 0f,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes
        )
        updateDownloadJob = viewModelScope.launch {
            updateManager.downloadApk(release)
                .catch { err ->
                    if (err is CancellationException || !currentCoroutineContext().isActive) {
                        throw err
                    }
                    val msg = updateManager.friendlyErrorMessage(err)
                    _updateState.value = AppUpdateState.Error(message = msg, release = release)
                    _showUpdateDialog.value = true
                    showMessage("Update download failed: $msg")
                }
                .collect { event ->
                    when (event) {
                        is ApkDownloadEvent.Progress -> {
                            _updateState.value = AppUpdateState.Downloading(
                                release = release,
                                progress = event.fraction,
                                downloadedBytes = event.downloadedBytes,
                                totalBytes = event.totalBytes
                            )
                        }
                        is ApkDownloadEvent.Completed -> {
                            _updateState.value = AppUpdateState.ReadyToInstall(
                                release = release,
                                apkPath = event.apkFile.absolutePath
                            )
                            _showUpdateDialog.value = true
                        }
                    }
                }
        }
    }

    fun retryUpdateDownload() {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        val current = _updateState.value
        val release = (current as? AppUpdateState.Error)?.release ?: return
        downloadUpdate(release)
    }

    fun cancelUpdateDownload() {
        val current = _updateState.value
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        if (current is AppUpdateState.Downloading) {
            _updateState.value = AppUpdateState.UpdateAvailable(
                currentVersion = BuildConfig.VERSION_NAME,
                release = current.release
            )
        }
        _showUpdateDialog.value = false
    }

    fun openUpdateDialog() {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        _showUpdateDialog.value = true
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun skipUpdateVersion(tagName: String) = viewModelScope.launch {
        prefsRepo.setDismissedUpdateTag(tagName)
        _showUpdateDialog.value = false
        showMessage("Skipped $tagName — you can still update anytime in Settings")
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun showMessage(msg: String) {
        statusMessage.value = msg
    }
}
