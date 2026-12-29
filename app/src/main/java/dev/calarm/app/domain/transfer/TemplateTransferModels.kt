package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VibrationPattern
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class TemplateTransferFormat(
    val extension: String,
    val mimeType: String,
    val displayName: String
) {
    JSON("calarm.json", "application/json", "JSON (.calarm.json)"),
    XML("calarm.xml", "application/xml", "XML (.calarm.xml)")
}

enum class ImportConflictStrategy {
    IMPORT_AS_COPY,
    REPLACE_EXISTING
}

@Serializable
data class TemplateExportBundle(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: String = Instant.now().toString(),
    val app: String = "Calarm",
    val templates: List<ExportedTemplate>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class ExportedTemplate(
    val name: String,
    val description: String = "",
    val icon: String = "schedule",
    val accentColor: String = "#6B8AFF",
    val enabled: Boolean = true,
    val isOverlay: Boolean = false,
    val priority: Int = 0,
    val schedule: ExportedSchedule = ExportedSchedule(),
    val items: List<ExportedItem> = emptyList()
)

@Serializable
data class ExportedSchedule(
    val type: String = ScheduleType.WEEKLY.name,
    val daysOfWeek: List<String> = emptyList(),
    val intervalDays: Int = 1,
    val anchorDate: String? = null,
    val specificDates: List<String> = emptyList()
)

@Serializable
data class ExportedItem(
    val title: String,
    val note: String = "",
    val entryType: String = EntryType.ALARM.name,
    val time: String,
    val enabled: Boolean = true,
    val alertMode: String = AlertMode.SOUND_AND_VIBRATE.name,
    val vibrationPattern: String = VibrationPattern.ESCALATING.name,
    val ringtoneTitle: String? = null,
    val crescendo: Boolean = true,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
    val dismissChallenge: String = DismissChallenge.SLIDE.name,
    val preNotifyMinutes: Int = 15
)

data class ImportPreview(
    val format: TemplateTransferFormat,
    val schemaVersion: Int,
    val templates: List<AlarmTemplate>,
    val warnings: List<String> = emptyList()
)

object TemplateTransferMapper {

    fun toExportBundle(templates: List<AlarmTemplate>): TemplateExportBundle =
        TemplateExportBundle(
            schemaVersion = TemplateExportBundle.CURRENT_SCHEMA_VERSION,
            exportedAt = Instant.now().toString(),
            templates = templates.map(::toExportedTemplate)
        )

    fun toExportedTemplate(template: AlarmTemplate): ExportedTemplate =
        ExportedTemplate(
            name = template.name,
            description = template.description,
            icon = template.iconName,
            accentColor = argbToHex(template.accentColorArgb),
            enabled = template.isEnabled,
            isOverlay = template.isOverlay,
            priority = template.priority,
            schedule = ExportedSchedule(
                type = template.scheduleType.name,
                daysOfWeek = template.daysOfWeek
                    .sortedBy { it.value }
                    .map { it.name.take(3) },
                intervalDays = template.intervalDays,
                anchorDate = template.anchorDate.toString(),
                specificDates = template.specificDates.sorted().map { it.toString() }
            ),
            items = template.items
                .sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute })
                .map { item ->
                    ExportedItem(
                        title = item.title,
                        note = item.note,
                        entryType = item.entryType.name,
                        time = "%02d:%02d".format(item.hour, item.minute),
                        enabled = item.isEnabled,
                        alertMode = item.alertMode.name,
                        vibrationPattern = item.vibrationPattern.name,
                        ringtoneTitle = item.ringtoneTitle,
                        crescendo = item.crescendoEnabled,
                        snoozeMinutes = item.snoozeDurationMin,
                        maxSnoozes = item.maxSnoozeCount,
                        dismissChallenge = item.dismissChallenge.name,
                        preNotifyMinutes = item.preNotifyMinutes
                    )
                }
        )

    fun fromExportBundle(
        bundle: TemplateExportBundle,
        format: TemplateTransferFormat
    ): ImportPreview {
        val warnings = mutableListOf<String>()
        if (bundle.schemaVersion > TemplateExportBundle.CURRENT_SCHEMA_VERSION) {
            warnings += "File uses schema v${bundle.schemaVersion}; some newer fields may be ignored."
        }
        if (bundle.templates.isEmpty()) {
            throw IllegalArgumentException("No templates found in import file.")
        }

        val domainTemplates = bundle.templates.mapIndexed { idx, exported ->
            val cleanName = exported.name.trim().ifBlank { "Imported Template ${idx + 1}" }
            val templateId = UUID.randomUUID().toString()
            val scheduleType = parseEnumOrDefault(exported.schedule.type, ScheduleType.WEEKLY) {
                warnings += "Unknown schedule type '${exported.schedule.type}' in '$cleanName', defaulted to WEEKLY."
            }
            val days = exported.schedule.daysOfWeek.mapNotNull(::parseDayOfWeek).toSet()
            val dates = exported.schedule.specificDates.mapNotNull { raw ->
                runCatching { LocalDate.parse(raw.trim()) }.getOrNull().also {
                    if (it == null) warnings += "Ignored invalid date '$raw' in '$cleanName'."
                }
            }.toSet()
            val anchor = exported.schedule.anchorDate?.let {
                runCatching { LocalDate.parse(it.trim()) }.getOrNull()
            } ?: LocalDate.now()

            val items = exported.items.mapIndexedNotNull { itemIdx, expItem ->
                val parsedTime = parseTime(expItem.time)
                if (parsedTime == null) {
                    warnings += "Skipped item '${expItem.title}' with invalid time '${expItem.time}'."
                    return@mapIndexedNotNull null
                }
                val (hour, minute) = parsedTime
                TemplateItem(
                    id = UUID.randomUUID().toString(),
                    templateId = templateId,
                    title = expItem.title.trim().ifBlank { "Alarm ${itemIdx + 1}" },
                    note = expItem.note.trim(),
                    entryType = parseEnumOrDefault(expItem.entryType, EntryType.ALARM),
                    hour = hour,
                    minute = minute,
                    isEnabled = expItem.enabled,
                    alertMode = parseEnumOrDefault(expItem.alertMode, AlertMode.SOUND_AND_VIBRATE),
                    vibrationPattern = parseEnumOrDefault(expItem.vibrationPattern, VibrationPattern.ESCALATING),
                    ringtoneUri = null, // Device-local URIs are never imported blindly
                    ringtoneTitle = expItem.ringtoneTitle,
                    crescendoEnabled = expItem.crescendo,
                    snoozeDurationMin = expItem.snoozeMinutes.coerceIn(1, 60),
                    maxSnoozeCount = expItem.maxSnoozes.coerceIn(0, 10),
                    dismissChallenge = parseEnumOrDefault(expItem.dismissChallenge, DismissChallenge.SLIDE),
                    preNotifyMinutes = expItem.preNotifyMinutes.coerceIn(0, 120)
                )
            }

            AlarmTemplate(
                id = templateId,
                name = cleanName,
                description = exported.description.trim(),
                iconName = exported.icon.ifBlank { "schedule" },
                accentColorArgb = hexToArgb(exported.accentColor) ?: 0xFF6B8AFF,
                isEnabled = exported.enabled,
                scheduleType = scheduleType,
                daysOfWeek = days,
                intervalDays = exported.schedule.intervalDays.coerceAtLeast(1),
                anchorDate = anchor,
                specificDates = dates,
                isOverlay = exported.isOverlay,
                priority = exported.priority,
                items = items
            )
        }

        return ImportPreview(
            format = format,
            schemaVersion = bundle.schemaVersion,
            templates = domainTemplates,
            warnings = warnings
        )
    }

    fun argbToHex(argb: Long): String {
        val rgb = argb and 0x00FFFFFFL
        return "#%06X".format(rgb)
    }

    fun hexToArgb(hex: String): Long? {
        val clean = hex.trim().removePrefix("#")
        return when (clean.length) {
            6 -> clean.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> clean.toLongOrNull(16)
            else -> null
        }
    }

    private fun parseTime(raw: String): Pair<Int, Int>? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    private fun parseDayOfWeek(raw: String): DayOfWeek? = when (raw.trim().uppercase().take(3)) {
        "MON" -> DayOfWeek.MONDAY
        "TUE" -> DayOfWeek.TUESDAY
        "WED" -> DayOfWeek.WEDNESDAY
        "THU" -> DayOfWeek.THURSDAY
        "FRI" -> DayOfWeek.FRIDAY
        "SAT" -> DayOfWeek.SATURDAY
        "SUN" -> DayOfWeek.SUNDAY
        else -> null
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(
        raw: String,
        default: T,
        onFallback: () -> Unit = {}
    ): T = enumValues<T>().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        ?: default.also { onFallback() }
}
