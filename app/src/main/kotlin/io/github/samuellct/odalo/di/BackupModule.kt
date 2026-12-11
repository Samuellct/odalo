package io.github.samuellct.odalo.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.samuellct.odalo.data.backup.AppFiles
import javax.inject.Qualifier
import javax.inject.Singleton

/** The DataStore of the automatic backup state, apart from the user settings. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BackupPreferences

@Module
@InstallIn(SingletonComponent::class)
object BackupModule {
    /** Stored as files/datastore/backup.preferences_pb; a backup carries only the settings file. */
    private const val STATE_FILE_NAME = "backup"

    @Provides
    fun provideAppFiles(@ApplicationContext context: Context): AppFiles = AppFiles.of(context)

    @Provides
    @Singleton
    @BackupPreferences
    fun provideBackupDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile(STATE_FILE_NAME) })
}
