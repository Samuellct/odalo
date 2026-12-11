package io.github.samuellct.odalo.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.samuellct.odalo.data.backup.AppFiles

@Module
@InstallIn(SingletonComponent::class)
object BackupModule {
    @Provides
    fun provideAppFiles(@ApplicationContext context: Context): AppFiles = AppFiles.of(context)
}
