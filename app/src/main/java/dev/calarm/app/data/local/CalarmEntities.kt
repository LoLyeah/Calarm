package dev.calarm.app.data.local

import androidx.room.ColumnInfo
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
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PrioritySettingsCodec
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TriggerKind
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.scheduler.ExistingTriggerRecord
import dev.calarm.app.domain.scheduler.PlannedTrigger
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val entityJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
}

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
    tableName = "priority_profiles",
    indices = [
        Index(value = ["sortOrder"], name = "index_priority_profiles_sortOrder"),
        Index(value = ["baseTier"], name = "index_priority_profiles_baseTier")
    ]
)
data class PriorityProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val baseTier: String,
    val isBuiltIn: Boolean,
    val sortOrder: Int,
    val accentColorArgb: Long,
    val configJson: String,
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
    indices = [
        Index("templateId"),
        Index(value = ["priorityProfileId"], name = "index_template_items_priorityProfileId")
    ]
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
    val preNotifyMinutes: Int,
    @ColumnInfo(defaultValue = "'HIGH'")
    val priorityTier: String = PriorityTier.HIGH.name,
    @ColumnInfo(defaultValue = "1")
    val useGlobalTierDefaults: Boolean = true,
    val overridesJson: String? = null,
    val priorityProfileId: String? = null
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

@Entity(
    tableName = "active_safety_nets",
    foreignKeys = [
        ForeignKey(
            entity = TemplateItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["templateItemId"], name = "index_active_safety_nets_templateItemId"),
        Index(value = ["nextRetriggerEpochMs"], name = "index_active_safety_nets_nextRetriggerEpochMs")
    ]
)
data class SafetyNetEntity(
    @PrimaryKey val instanceKey: String,
    val templateItemId: String,
    val scheduledDateIso: String,
    val phase: String,
    val attemptCount: Int,
    val nextRetriggerEpochMs: Long?,
    val lastTriggeredEpochMs: Long,
    val acknowledgedAtEpochMs: Long?,
    val confirmationAction: String?,
    val payloadSnapshotJson: String
)

@Entity(
    tableName = "scheduled_triggers",
    indices = [
        Index(value = ["requestCode"], unique = true, name = "index_scheduled_triggers_requestCode"),
        Index(value = ["instanceKey"], name = "index_scheduled_triggers_instanceKey")
    ]
)
data class ScheduledTriggerEntity(
    @PrimaryKey val triggerId: String,
    val requestCode: Int,
    val instanceKey: String,
    val triggerKind: String,
    val slotIndex: Int,
    val triggerEpochMs: Long,
    val priorityTier: String,
    val action: String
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

fun PriorityProfileEntity.toDomain(): PriorityProfile {
    val tier = runCatching { PriorityTier.valueOf(baseTier) }.getOrDefault(PriorityTier.HIGH)
    val fallback = PrioritySettings().profileFor(tier)
    val decodedConfig = PrioritySettingsCodec.decodeTierProfileLenient(configJson, fallback)
    return PriorityProfile(
        id = id,
        name = name.ifBlank { tier.displayName },
        baseTier = tier,
        isBuiltIn = isBuiltIn,
        sortOrder = sortOrder,
        accentColorArgb = PriorityProfile.ensureOpaqueColor(accentColorArgb),
        config = decodedConfig,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

fun PriorityProfile.toEntity(): PriorityProfileEntity = PriorityProfileEntity(
    id = id,
    name = name,
    baseTier = baseTier.name,
    isBuiltIn = isBuiltIn,
    sortOrder = sortOrder,
    accentColorArgb = PriorityProfile.ensureOpaqueColor(accentColorArgb),
    configJson = PrioritySettingsCodec.encodeTierProfile(config.copy(tier = baseTier)),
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
    preNotifyMinutes = preNotifyMinutes,
    priorityTier = runCatching { PriorityTier.valueOf(priorityTier) }.getOrDefault(PriorityTier.HIGH),
    priorityProfileId = priorityProfileId?.takeIf { it.isNotBlank() },
    useGlobalTierDefaults = useGlobalTierDefaults,
    overrides = overridesJson?.takeIf { it.isNotBlank() }?.let { raw ->
        runCatching { entityJson.decodeFromString(ItemPriorityOverrides.serializer(), raw) }.getOrNull()
    }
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
    preNotifyMinutes = preNotifyMinutes,
    priorityTier = priorityTier.name,
    useGlobalTierDefaults = useGlobalTierDefaults,
    overridesJson = overrides?.let { entityJson.encodeToString(ItemPriorityOverrides.serializer(), it) },
    priorityProfileId = priorityProfileId?.takeIf { it.isNotBlank() }
)

fun InstanceOverrideEntity.toDomain(): InstanceOverride? {
    val parsedDate = runCatching { LocalDate.parse(targetDateIso) }.getOrNull() ?: return null
    return InstanceOverride(
        id = id,
        templateItemId = templateItemId,
        targetDate = parsedDate,
        overrideType = runCatching { OverrideType.valueOf(overrideType) }.getOrDefault(OverrideType.DELAYED),
        adjustedTriggerEpochMs = adjustedTriggerEpochMs,
        delayMinutes = delayMinutes,
        snoozeCountUsed = snoozeCountUsed
    )
}

fun InstanceOverride.toEntity(): InstanceOverrideEntity = InstanceOverrideEntity(
    id = id,
    templateItemId = templateItemId,
    targetDateIso = targetDate.toString(),
    overrideType = overrideType.name,
    adjustedTriggerEpochMs = adjustedTriggerEpochMs,
    delayMinutes = delayMinutes,
    snoozeCountUsed = snoozeCountUsed
)

fun SafetyNetEntity.toDomain(): SafetyNetState = SafetyNetState(
    instanceKey = instanceKey,
    templateItemId = templateItemId,
    scheduledDate = runCatching { LocalDate.parse(scheduledDateIso) }.getOrDefault(LocalDate.now()),
    phase = runCatching { SafetyNetPhase.valueOf(phase) }.getOrDefault(SafetyNetPhase.IDLE),
    attemptCount = attemptCount,
    nextRetriggerEpochMs = nextRetriggerEpochMs,
    lastTriggeredEpochMs = lastTriggeredEpochMs,
    acknowledgedAtEpochMs = acknowledgedAtEpochMs,
    confirmationAction = confirmationAction,
    payloadSnapshotJson = payloadSnapshotJson
)

fun SafetyNetState.toEntity(): SafetyNetEntity = SafetyNetEntity(
    instanceKey = instanceKey,
    templateItemId = templateItemId,
    scheduledDateIso = scheduledDate.toString(),
    phase = phase.name,
    attemptCount = attemptCount,
    nextRetriggerEpochMs = nextRetriggerEpochMs,
    lastTriggeredEpochMs = lastTriggeredEpochMs,
    acknowledgedAtEpochMs = acknowledgedAtEpochMs,
    confirmationAction = confirmationAction,
    payloadSnapshotJson = payloadSnapshotJson
)

fun ScheduledTriggerEntity.toExistingRecord(): ExistingTriggerRecord = ExistingTriggerRecord(
    triggerId = triggerId,
    requestCode = requestCode,
    instanceKey = instanceKey,
    triggerKind = runCatching { TriggerKind.valueOf(triggerKind) }.getOrDefault(TriggerKind.MAIN),
    slotIndex = slotIndex,
    triggerEpochMs = triggerEpochMs,
    priorityTier = runCatching { PriorityTier.valueOf(priorityTier) }.getOrDefault(PriorityTier.HIGH),
    action = action
)

fun PlannedTrigger.toEntity(): ScheduledTriggerEntity = ScheduledTriggerEntity(
    triggerId = triggerId,
    requestCode = requestCode,
    instanceKey = instanceKey,
    triggerKind = kind.name,
    slotIndex = slotIndex,
    triggerEpochMs = triggerEpochMs,
    priorityTier = priorityTier.name,
    action = action
)
