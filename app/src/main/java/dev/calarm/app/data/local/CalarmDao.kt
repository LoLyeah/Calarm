package dev.calarm.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(entity: AlarmTemplateEntity)

    @Query("DELETE FROM alarm_templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)

    @Query("UPDATE alarm_templates SET isEnabled = :enabled, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun setTemplateEnabled(id: String, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: TemplateItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<TemplateItemEntity>)

    @Query("DELETE FROM template_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: String)

    @Query("DELETE FROM template_items WHERE templateId = :templateId")
    suspend fun deleteItemsForTemplate(templateId: String)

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
        deleteItemsForTemplate(template.id)
        if (items.isNotEmpty()) {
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: InstanceOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverrides(overrides: List<InstanceOverrideEntity>)

    @Query("DELETE FROM instance_overrides WHERE templateItemId = :itemId AND targetDateIso = :dateIso")
    suspend fun deleteOverride(itemId: String, dateIso: String)

    @Query("DELETE FROM instance_overrides WHERE targetDateIso < :cutoffIso")
    suspend fun purgeOldOverrides(cutoffIso: String)
}
