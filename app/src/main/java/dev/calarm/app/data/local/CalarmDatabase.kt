package dev.calarm.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AlarmTemplateEntity::class,
        TemplateItemEntity::class,
        TemplateSpecificDateEntity::class,
        InstanceOverrideEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CalarmDatabase : RoomDatabase() {
    abstract fun calarmDao(): CalarmDao
}
