package io.github.samuellct.odalo.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.samuellct.odalo.di.PhotoModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/** Turns a picture (camera or gallery) into a reduced JPEG: readable as a receipt, light in the backup. */
class PhotoReducer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val photos: ExpensePhotos,
) {
    /** Writes the reduced picture of [source] to a new staging file and returns it. */
    suspend fun reduce(source: Uri): File = withContext(Dispatchers.IO) {
        val decoder = ImageDecoder.createSource(context.contentResolver, source)
        // ImageDecoder turns the picture upright from its EXIF orientation.
        val bitmap = ImageDecoder.decodeBitmap(decoder) { imageDecoder, info, _ ->
            val longSide = max(info.size.width, info.size.height)
            if (longSide > MAX_SIDE_PX) {
                val scale = MAX_SIDE_PX.toFloat() / longSide
                imageDecoder.setTargetSize(
                    (info.size.width * scale).roundToInt(),
                    (info.size.height * scale).roundToInt(),
                )
            }
            imageDecoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val target = photos.newStagingFile()
        try {
            target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            target.delete()
            throw e
        } finally {
            bitmap.recycle()
        }
        target
    }

    /** Where the camera app writes the next shot: one file, overwritten by each shot. */
    fun cameraTarget(): Uri {
        val folder = File(context.cacheDir, PhotoModule.CAMERA_FOLDER).apply { mkdirs() }
        return FileProvider.getUriForFile(context, "${context.packageName}.files", File(folder, "shot.jpg"))
    }

    /** Decodes a stored photo no larger than [maxSidePx], for the thumbnail or the full view. */
    suspend fun load(file: File, maxSidePx: Int): Bitmap = withContext(Dispatchers.IO) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { imageDecoder, info, _ ->
            val longSide = max(info.size.width, info.size.height)
            if (longSide > maxSidePx) {
                val scale = maxSidePx.toFloat() / longSide
                imageDecoder.setTargetSize(
                    (info.size.width * scale).roundToInt(),
                    (info.size.height * scale).roundToInt(),
                )
            }
        }
    }

    companion object {
        const val MAX_SIDE_PX = 2_560
        const val JPEG_QUALITY = 85
    }
}
