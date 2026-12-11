package io.github.samuellct.odalo.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.samuellct.odalo.data.photo.ExpensePhotos
import java.io.File
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object PhotoModule {
    /** Folder of the camera's output, shared with the camera app through the file provider. */
    const val CAMERA_FOLDER = "camera"

    @Provides
    fun provideExpensePhotos(@ApplicationContext context: Context, clock: Clock): ExpensePhotos =
        ExpensePhotos(
            filesDir = context.filesDir,
            // Not in the cache: a file renamed out of the cache keeps the cache's group, and the
            // system would count the stored invoice as cache.
            stagingDir = File(context.noBackupFilesDir, "staged"),
            clock = clock,
        )
}
