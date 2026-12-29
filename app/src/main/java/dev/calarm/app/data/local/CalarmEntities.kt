package dev.calarm.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DayOfWeekMask
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VibrationPattern
import java.time.LocalDate

@Entity(tableName = "alarm_templates")
data class AlarmTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconName: String,
    val accentColorArgb: Long,
    val isEnabled: Boolean,
    val scheduleType: String,
    val daysOfWeekBitmask: Int,
    val intervalDays: Int,
    val anchorDateIso: String,
    val isOverlay: Boolean,
    val priority: Int,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "template_items",
    foreignKeys = [
        ForeignKey(
            entity = AlarmTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("templateId")]
)
data class TemplateItemEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val title: String,
    val note: String,
    val entryType: String,
    val hour: Int,
    val minute: Int,
    val isEnabled: Boolean,
    val alertMode: String,
    val vibrationPattern: String,
    val ringtoneUri: String?,
    val ringtoneTitle: String?,
    val crescendoEnabled: Boolean,
    val snoozeDurationMin: Int,
    val maxSnoozeCount: Int,
    val dismissChallenge: String,
    val preNotifyMinutes: Int
)

@Entity(
    tableName = "template_specific_dates",
    primaryKeys = ["templateId", "localDateIso"],
    foreignKeys = [
        ForeignKey(
            entity = AlarmTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("templateId")]
)
data class TemplateSpecificDateEntity(
    val templateId: String,
    val localDateIso: String
)

@Entity(
    tableName = "instance_overrides",
    foreignKeys = [
        ForeignKey(
            entity = TemplateItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("templateItemId"), Index("targetDateIso")]
)
data class InstanceOverrideEntity(
    @PrimaryKey val id: String,
    val templateItemId: String,
    val targetDateIso: String,
    val overrideType: String,
    val adjustedTriggerEpochMs: Long?,
    val delayMinutes: Int,
    val snoozeCountUsed: Int
)

data class TemplateWithDetails(
    @Embedded val template: AlarmTemplateEntity,
    @Relation(parentColumn = "id", entityColumn = "templateId")
    val items: List<TemplateItemEntity>,
    @Relation(parentColumn = "id", entityColumn = "templateId")
    val specificDates: List<TemplateSpecificDateEntity>
)

fun TemplateWithDetails.toDomain(): AlarmTemplate = AlarmTemplate(
    id = template.id,
    name = template.name,
    description = template.description,
    iconName = template.iconName,
    accentColorArgb = template.accentColorArgb,
    isEnabled = template.isEnabled,
    scheduleType = runCatching { ScheduleType.valueOf(template.scheduleType) }.getOrDefault(ScheduleType.WEEKLY),
    daysOfWeek = DayOfWeekMask.fromBitmask(template.daysOfWeekBitmask),
    intervalDays = template.intervalDays,
    anchorDate = runCatching { LocalDate.parse(template.anchorDateIso) }.getOrDefault(LocalDate.now()),
    specificDates = specificDates.mapNotNull { runCatching { LocalDate.parse(it.localDateIso) }.getOrNull() }.toSet(),
    isOverlay = template.isOverlay,
    priority = template.priority,
    items = items.map { it.toDomain() }.sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute }),
    createdAtEpochMs = template.createdAtEpochMs,
    updatedAtEpochMs = template.updatedAtEpochMs
)

fun AlarmTemplate.toEntity(): AlarmTemplateEntity = AlarmTemplateEntity(
    id = id,
    name = name,
    description = description,
    iconName = iconName,
    accentColorArgb = accentColorArgb,
    isEnabled = isEnabled,
    scheduleType = scheduleType.name,
    daysOfWeekBitmask = DayOfWeekMask.toBitmask(daysOfWeek),
    intervalDays = intervalDays,
    anchorDateIso = anchorDate.toString(),
    isOverlay = isOverlay,
    priority = priority,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun TemplateItemEntity.toDomain(): TemplateItem = TemplateItem(
    id = id,
    templateId = templateId,
    title = title,
    note = note,
    entryType = runCatching { EntryType.valueOf(entryType) }.getOrDefault(EntryType.ALARM),
    hour = hour,
    minute = minute,
    isEnabled = isEnabled,
    alertMode = runCatching { AlertMode.valueOf(alertMode) }.getOrDefault(AlertMode.SOUND_AND_VIBRATE),
    vibrationPattern = runCatching { VibrationPattern.valueOf(vibrationPattern) }.getOrDefault(VibrationPattern.ESCALATING),
    ringtoneUri = ringtoneUri,
    ringtoneTitle = ringtoneTitle,
    crescendoEnabled = crescendoEnabled,
    snoozeDurationMin = snoozeDurationMin,
    maxSnoozeCount = maxSnoozeCount,
    dismissChallenge = runCatching { DismissChallenge.valueOf(dismissChallenge) }.getOrDefault(DismissChallenge.SLIDE),
    preNotifyMinutes = preNotifyMinutes
)

fun TemplateItem.toEntity(): TemplateItemEntity = TemplateItemEntity(
    id = id,
    templateId = templateId,
    title = title,
    note = note,
    entryType = entryType.name,
    hour = hour,
    minute = minute,
    isEnabled = isEnabled,
    alertMode = alertMode.name,
    vibrationPattern = vibrationPattern.name,
    ringtoneUri = ringtoneUri,
    ringtoneTitle = ringtoneTitle,
    crescendoEnabled = crescendoEnabled,
    snoozeDurationMin = snoozeDurationMin,
    maxSnoozeCount = maxSnoozeCount,
    dismissChallenge = dismissChallenge.name,
    preNotifyMinutes = preNotifyMinutes
)

fun InstanceOverrideEntity.toDomain(): InstanceOverride = InstanceOverride(
    id = id,
    templateItemId = templateItemId,
    targetDate = LocalDate.parse(targetDateIso),
    overrideType = runCatching { OverrideType.valueOf(overrideType) }.getOrDefault(OverrideType.DELAYED),
    adjustedTriggerEpochMs = adjustedTriggerEpochMs,
    delayMinutes = delayMinutes,
    snoozeCountUsed = snoozeCountUsed
)

fun InstanceOverride.toEntity(): InstanceOverrideEntity = InstanceOverrideEntity(
    id = id,
    templateItemId = templateItemId,
    targetDateIso = targetDate.toString(),
    overrideType = overrideType.name,
    adjustedTriggerEpochMs = adjustedTriggerEpochMs,
    delayMinutes = delayMinutes,
    snoozeCountUsed = snoozeCountUsed
)
