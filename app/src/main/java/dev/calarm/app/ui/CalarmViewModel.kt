package dev.calarm.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.ThemePolarity
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.domain.transfer.ImportConflictStrategy
import dev.calarm.app.domain.transfer.ImportPreview
import dev.calarm.app.domain.transfer.TemplateTransferCodec
import dev.calarm.app.domain.transfer.TemplateTransferFormat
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

data class CalarmUiState(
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
    private val repository: CalarmRepository,
    private val prefsRepo: UserPreferencesRepository
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val pendingImport = MutableStateFlow<ImportPreview?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val clockTicker = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(15_000L)
        }
    }

    private data class CoreInputs(
        val now: LocalDateTime,
        val templates: List<AlarmTemplate>,
        val overrides: List<InstanceOverride>,
        val prefs: UserPreferences
    )

    private val coreInputs = combine(
        clockTicker,
        repository.templates,
        repository.overrides,
        prefsRepo.preferences
    ) { now, templates, overrides, prefs ->
        CoreInputs(now, templates, overrides, prefs)
    }

    val uiState: StateFlow<CalarmUiState> = combine(
        coreInputs,
        selectedMonth,
        selectedDate,
        pendingImport,
        statusMessage
    ) { core, month, date, importPreview, message ->
        val today = core.now.toLocalDate()
        val todayTemplates = ScheduleResolver.templatesActiveOn(today, core.templates)
        val todayInstances = ScheduleResolver.resolveForDate(today, core.templates, core.overrides)
        val nextUpcoming = ScheduleResolver.findNextUpcoming(core.now, core.templates, core.overrides)

        val selTemplates = ScheduleResolver.templatesActiveOn(date, core.templates)
        val selInstances = ScheduleResolver.resolveForDate(date, core.templates, core.overrides)

        CalarmUiState(
            now = core.now,
            templates = core.templates,
            overrides = core.overrides,
            todayTemplates = todayTemplates,
            todayInstances = todayInstances,
            nextUpcoming = nextUpcoming,
            selectedCalendarMonth = month,
            selectedCalendarDate = date,
            selectedDateTemplates = selTemplates,
            selectedDateInstances = selInstances,
            preferences = core.prefs,
            pendingImport = importPreview,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalarmUiState()
    )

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
        format: TemplateTransferFormat
    ): String = TemplateTransferCodec.export(templates, format)

    fun parseImportContent(raw: String, hintFormat: TemplateTransferFormat? = null) {
        runCatching {
            TemplateTransferCodec.parse(raw, hintFormat)
        }.onSuccess { preview ->
            pendingImport.value = preview
        }.onFailure { err ->
            showMessage("Import failed: ${err.message ?: "Invalid file"}")
        }
    }

    fun confirmImport(strategy: ImportConflictStrategy) = viewModelScope.launch {
        val preview = pendingImport.value ?: return@launch
        val count = repository.importTemplates(preview.templates, strategy)
        pendingImport.value = null
        showMessage("Imported $count template${if (count == 1) "" else "s"} (${preview.format.name})")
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
        prefsRepo.setDefaultSnoozeMinutes(minutes)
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
