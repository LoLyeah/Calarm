package dev.calarm.app.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.calarm.app.data.local.CalarmDao
import dev.calarm.app.data.local.CalarmDatabase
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
        ).fallbackToDestructiveMigration(dropAllTables = false)
            .build()

    @Provides
    fun provideCalarmDao(db: CalarmDatabase): CalarmDao = db.calarmDao()
}
