package com.autorecorder.app.di

import android.content.Context
import androidx.room.Room
import com.autorecorder.app.database.AppDatabase
import com.autorecorder.app.database.MIGRATION_1_2
import com.autorecorder.app.database.RecentActivityDao
import com.autorecorder.app.database.RecordingDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            // Preserve existing recordings across the v1 -> v2 schema change.
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideRecordingDao(db: AppDatabase): RecordingDao = db.recordingDao()

    @Provides
    fun provideRecentActivityDao(db: AppDatabase): RecentActivityDao = db.recentActivityDao()
}
