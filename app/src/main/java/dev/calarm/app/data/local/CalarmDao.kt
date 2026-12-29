package dev.calarm.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CalarmDao {

    @Transaction
    @Query("SELECT * FROM alarm_templates ORDER BY priority DESC, createdAtEpochMs ASC")
    fun observeAllTemplates(): Flow<List<TemplateWithDetails>>

    @Transaction
    @Query("SELECT * FROM alarm_templates ORDER BY priority DESC, createdAtEpochMs ASC")
    suspend fun getAllTemplates(): List<TemplateWithDetails>

    @Transaction
    @Query("SELECT * FROM alarm_templates WHERE id = :id")
    fun observeTemplateById(id: String): Flow<TemplateWithDetails?>

    @Transaction
    @Query("SELECT * FROM alarm_templates WHERE id = :id")
    suspend fun getTemplateById(id: String): TemplateWithDetails?

    @Query("SELECT COUNT(*) FROM alarm_templates")
    suspend fun getTemplateCount(): Int

    @Upsert
    suspend fun upsertTemplate(entity: AlarmTemplateEntity)

    @Query("DELETE FROM alarm_templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)

    @Query("UPDATE alarm_templates SET isEnabled = :enabled, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun setTemplateEnabled(id: String, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Upsert
    suspend fun upsertItem(item: TemplateItemEntity)

    @Upsert
    suspend fun upsertItems(items: List<TemplateItemEntity>)

    @Query("DELETE FROM template_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: String)

    @Query("DELETE FROM template_items WHERE templateId = :templateId")
    suspend fun deleteItemsForTemplate(templateId: String)

    @Query("DELETE FROM template_items WHERE templateId = :templateId AND id NOT IN (:keepIds)")
    suspend fun deleteRemovedItemsForTemplate(templateId: String, keepIds: List<String>)

    @Query("UPDATE template_items SET isEnabled = :enabled WHERE id = :itemId")
    suspend fun setItemEnabled(itemId: String, enabled: Boolean)

    @Query("DELETE FROM template_specific_dates WHERE templateId = :templateId")
    suspend fun deleteSpecificDatesForTemplate(templateId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecificDates(dates: List<TemplateSpecificDateEntity>)

    @Query("DELETE FROM template_specific_dates WHERE templateId = :templateId AND localDateIso = :dateIso")
    suspend fun removeSpecificDate(templateId: String, dateIso: String)

    @Transaction
    suspend fun saveFullTemplate(
        template: AlarmTemplateEntity,
        items: List<TemplateItemEntity>,
        dates: List<TemplateSpecificDateEntity>
    ) {
        upsertTemplate(template)
        if (items.isEmpty()) {
            deleteItemsForTemplate(template.id)
        } else {
            deleteRemovedItemsForTemplate(template.id, items.map { it.id })
            upsertItems(items)
        }
        deleteSpecificDatesForTemplate(template.id)
        if (dates.isNotEmpty()) {
            insertSpecificDates(dates)
        }
    }

    @Query("SELECT * FROM instance_overrides")
    fun observeAllOverrides(): Flow<List<InstanceOverrideEntity>>

    @Query("SELECT * FROM instance_overrides")
    suspend fun getAllOverrides(): List<InstanceOverrideEntity>

    @Upsert
    suspend fun upsertOverride(override: InstanceOverrideEntity)

    @Upsert
    suspend fun upsertOverrides(overrides: List<InstanceOverrideEntity>)

    @Query("DELETE FROM instance_overrides WHERE templateItemId = :itemId AND targetDateIso = :dateIso")
    suspend fun deleteOverride(itemId: String, dateIso: String)

    @Query("DELETE FROM instance_overrides WHERE targetDateIso < :cutoffIso")
    suspend fun purgeOldOverrides(cutoffIso: String)

    @Query("SELECT * FROM active_safety_nets ORDER BY lastTriggeredEpochMs DESC")
    fun observeAllSafetyNets(): Flow<List<SafetyNetEntity>>

    @Query("SELECT * FROM active_safety_nets ORDER BY lastTriggeredEpochMs DESC")
    suspend fun getAllSafetyNets(): List<SafetyNetEntity>

    @Query("SELECT * FROM active_safety_nets WHERE instanceKey = :instanceKey")
    suspend fun getSafetyNetByKey(instanceKey: String): SafetyNetEntity?

    @Upsert
    suspend fun upsertSafetyNet(entity: SafetyNetEntity)

    @Query("DELETE FROM active_safety_nets WHERE instanceKey = :instanceKey")
    suspend fun deleteSafetyNet(instanceKey: String)

    @Query("DELETE FROM active_safety_nets WHERE scheduledDateIso < :cutoffIso")
    suspend fun purgeOldSafetyNets(cutoffIso: String)

    @Query("SELECT * FROM scheduled_triggers ORDER BY triggerEpochMs ASC")
    suspend fun getAllScheduledTriggers(): List<ScheduledTriggerEntity>

    @Upsert
    suspend fun upsertScheduledTriggers(triggers: List<ScheduledTriggerEntity>)

    @Query("DELETE FROM scheduled_triggers WHERE triggerId IN (:triggerIds)")
    suspend fun deleteScheduledTriggersByIds(triggerIds: List<String>)

    @Query("DELETE FROM scheduled_triggers")
    suspend fun deleteAllScheduledTriggers()

    @Transaction
    suspend fun syncScheduledTriggers(
        toDeleteIds: List<String>,
        toUpsert: List<ScheduledTriggerEntity>
    ) {
        if (toDeleteIds.isNotEmpty()) {
            deleteScheduledTriggersByIds(toDeleteIds)
        }
        if (toUpsert.isNotEmpty()) {
            upsertScheduledTriggers(toUpsert)
        }
    }
}
