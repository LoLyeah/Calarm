package dev.calarm.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AlarmTemplateEntity::class,
        TemplateItemEntity::class,
        TemplateSpecificDateEntity::class,
        InstanceOverrideEntity::class,
        SafetyNetEntity::class,
        ScheduledTriggerEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class CalarmDatabase : RoomDatabase() {
    abstract fun calarmDao(): CalarmDao
}
