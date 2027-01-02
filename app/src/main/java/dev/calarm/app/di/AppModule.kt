package dev.calarm.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.calarm.app.data.local.CalarmDao
import dev.calarm.app.data.local.CalarmDatabase
import dev.calarm.app.data.local.CalarmMigrations
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CalarmDatabase =
        Room.databaseBuilder(
            context,
            CalarmDatabase::class.java,
            "calarm.db"
        )
            .addMigrations(
                CalarmMigrations.MIGRATION_1_2,
                CalarmMigrations.MIGRATION_2_3
            )
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CalarmMigrations.seedBuiltInPriorityProfiles(db)
                    }
                }
            )
            .build()

    @Provides
    fun provideCalarmDao(db: CalarmDatabase): CalarmDao = db.calarmDao()
}
