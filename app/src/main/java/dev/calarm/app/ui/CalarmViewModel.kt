package dev.calarm.app.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
import dev.calarm.app.service.AlarmReceiver
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.service.AlertVibrationController
import dev.calarm.app.service.NotificationHelper
import dev.calarm.app.service.ReliabilityDiagnosticsEngine
import dev.calarm.app.ui.ringing.AlarmRingingActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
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

    fun formatTime(dt: LocalDateTime): String {
        val pattern = if (preferences.use24HourClock) "HH:mm" else "h:mm a"
        return dt.format(DateTimeFormatter.ofPattern(pattern))
    }

    fun formatHourMinute(hour: Int, minute: Int): String {
        val dt = LocalDateTime.of(2026, 1, 1, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return formatTime(dt)
    }

    fun formatAlertTime(rawTime: String): String {
        val parsed = runCatching { LocalTime.parse(rawTime, DateTimeFormatter.ofPattern("HH:mm")) }.getOrNull()
            ?: return rawTime
        val pattern = if (preferences.use24HourClock) "HH:mm" else "h:mm a"
        return parsed.format(DateTimeFormatter.ofPattern(pattern))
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
}

@HiltViewModel
class CalarmViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: CalarmRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val diagnosticsEngine: ReliabilityDiagnosticsEngine,
    private val notificationHelper: NotificationHelper,
    private val vibrationController: AlertVibrationController
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val pendingImport = MutableStateFlow<ImportPreview?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val systemHealth = MutableStateFlow(diagnosticsEngine.evaluate())

    val activeAlertState: StateFlow<ActiveAlertState?> = AlarmRingingService.activeAlertState

    private val clockTicker = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(30_000L)
        }
    }

    private data class CoreInputs(
        val now: LocalDateTime,
        val templates: List<AlarmTemplate>,
        val overrides: List<InstanceOverride>,
        val prefs: UserPreferences,
        val safetyNets: List<SafetyNetState>
    )

    private val coreInputs = combine(
        clockTicker,
        repository.templates,
        repository.overrides,
        prefsRepo.preferences,
        repository.safetyNets
    ) { now, templates, overrides, prefs, safetyNets ->
        CoreInputs(now, templates, overrides, prefs, safetyNets)
    }

    private data class UiOverlayInputs(
        val month: YearMonth,
        val date: LocalDate,
        val importPreview: ImportPreview?,
        val message: String?,
        val health: SystemHealthSnapshot
    )

    private val uiOverlayInputs = combine(
        selectedMonth,
        selectedDate,
        pendingImport,
        statusMessage,
        systemHealth
    ) { month, date, importPreview, message, health ->
        UiOverlayInputs(month, date, importPreview, message, health)
    }

    val uiState: StateFlow<CalarmUiState> = combine(
        coreInputs,
        uiOverlayInputs
    ) { core, overlay ->
        val today = core.now.toLocalDate()
        val prioritySettings = core.prefs.prioritySettings
        val todayTemplates = ScheduleResolver.templatesActiveOn(today, core.templates)
        val todayInstances = ScheduleResolver.resolveForDate(
            date = today,
            templates = core.templates,
            overrides = core.overrides,
            prioritySettings = prioritySettings
        )
        val nextUpcoming = ScheduleResolver.findNextUpcoming(
            now = core.now,
            templates = core.templates,
            overrides = core.overrides,
            prioritySettings = prioritySettings
        )

        val selTemplates = ScheduleResolver.templatesActiveOn(overlay.date, core.templates)
        val selInstances = ScheduleResolver.resolveForDate(
            date = overlay.date,
            templates = core.templates,
            overrides = core.overrides,
            prioritySettings = prioritySettings
        )

        val activeSafetyNets = core.safetyNets.filter { it.isActiveIncident }

        CalarmUiState(
            isLoaded = true,
            now = core.now,
            templates = core.templates,
            overrides = core.overrides,
            todayTemplates = todayTemplates,
            todayInstances = todayInstances,
            nextUpcoming = nextUpcoming,
            selectedCalendarMonth = overlay.month,
            selectedCalendarDate = overlay.date,
            selectedDateTemplates = selTemplates,
            selectedDateInstances = selInstances,
            preferences = core.prefs,
            prioritySettings = prioritySettings,
            systemHealth = overlay.health,
            activeSafetyNets = activeSafetyNets,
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

    fun refreshSystemHealth() {
        notificationHelper.ensureChannels()
        systemHealth.value = diagnosticsEngine.evaluate()
    }

    fun updatePrioritySettings(settings: PrioritySettings) = viewModelScope.launch {
        repository.updatePrioritySettings(settings)
        showMessage("Updated priority defaults")
    }

    fun updateTierDefault(profile: TierDefaultProfile) = viewModelScope.launch {
        repository.updateTierDefault(profile)
        showMessage("Saved ${profile.tier.displayName} defaults")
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
        snoozeDurationMin: Int? = null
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
            snoozeDurationMin = snoozeDurationMin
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
        val pattern = if (current.preferences.use24HourClock) "HH:mm" else "h:mm a"
        val formattedTime = LocalTime.now().format(DateTimeFormatter.ofPattern(pattern))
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

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun showMessage(msg: String) {
        statusMessage.value = msg
    }
}
