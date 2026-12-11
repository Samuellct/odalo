package io.github.samuellct.odalo.ui.expense

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.data.photo.ExpensePhotos
import io.github.samuellct.odalo.data.photo.PhotoReducer
import io.github.samuellct.odalo.domain.repository.ExpenseRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import io.github.samuellct.odalo.ui.navigation.ExpenseFormRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Adds an expense, or edits the one named by the route, with its invoice photo. */
@HiltViewModel
class ExpenseFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val vehicleRepository: VehicleRepository,
    private val photos: ExpensePhotos,
    private val reducer: PhotoReducer,
    private val clock: Clock,
) : ViewModel() {
    private val expenseId = savedStateHandle.toRoute<ExpenseFormRoute>().id

    val isNew: Boolean get() = expenseId == 0L

    /** Null until the vehicle and, when editing, the stored expense have been read. */
    var form by mutableStateOf<ExpenseForm?>(null)
        private set

    /** Errors are shown only after a first save attempt, not while typing. */
    var showErrors by mutableStateOf(false)
        private set

    /** True while a picture is being reduced. */
    var photoBusy by mutableStateOf(false)
        private set

    /** True when the last picture could not be read. */
    var photoFailed by mutableStateOf(false)
        private set

    private var vehicleId = 0L

    /** The photo stored with the expense when the form opened. */
    private var storedPhoto: String? = null

    init {
        viewModelScope.launch {
            vehicleId = vehicleRepository.observeAll().first().minBy { it.id }.id
            form = if (isNew) {
                ExpenseForm.new(LocalDate.now(clock))
            } else {
                expenseRepository.observe(expenseId).first()?.let { expense ->
                    storedPhoto = expense.photoPath
                    ExpenseForm.from(expense)
                }
            }
        }
    }

    fun update(transform: ExpenseForm.() -> ExpenseForm) {
        form = form?.transform()
    }

    /** Where the camera app writes the shot. */
    fun cameraTarget(): Uri = reducer.cameraTarget()

    /** Reduces the picture taken or chosen, which becomes the form's photo. */
    fun usePicture(source: Uri) {
        photoBusy = true
        photoFailed = false
        viewModelScope.launch {
            try {
                val staged = reducer.reduce(source)
                update { copy(photo = FormPhoto.Staged(staged.absolutePath)) }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                // ImageDecoder reports unreadable pictures with IOException, missing ones otherwise.
                Log.w(TAG, "picture not readable", e)
                photoFailed = true
            } finally {
                photoBusy = false
            }
        }
    }

    fun removePhoto() {
        photoFailed = false
        update { copy(photo = null) }
    }

    /** The file of a photo of the form, for the thumbnail and the full view. */
    fun fileOf(photo: FormPhoto): File? = when (photo) {
        is FormPhoto.Stored -> photos.file(photo.relativePath)
        is FormPhoto.Staged -> File(photo.absolutePath)
    }

    /** The picture of [photo], at most [maxSidePx] on its long side; null when it cannot be read. */
    suspend fun load(photo: FormPhoto, maxSidePx: Int): Bitmap? = fileOf(photo)?.let { file ->
        try {
            reducer.load(file, maxSidePx)
        } catch (e: IOException) {
            Log.w(TAG, "photo not readable", e)
            null
        }
    }

    /**
     * Saves the expense, then places a new photo under its id and deletes the photo it replaces,
     * then calls [onSaved]. With errors it only shows them.
     */
    fun save(onSaved: () -> Unit) {
        val current = form ?: return
        val expense = current.toExpense(expenseId, vehicleId)
        if (expense == null || photoBusy) {
            showErrors = expense == null
            return
        }
        viewModelScope.launch {
            val id = if (isNew) expenseRepository.add(expense) else expenseId.also { expenseRepository.update(expense) }
            val staged = current.photo as? FormPhoto.Staged
            val finalPath = if (staged == null) {
                expense.photoPath
            } else {
                photos.place(File(staged.absolutePath), id).also { path ->
                    expenseRepository.update(expense.copy(id = id, photoPath = path))
                }
            }
            if (storedPhoto != finalPath) photos.delete(storedPhoto)
            onSaved()
        }
    }

    /** Deletes the expense being edited and its photo, then calls [onDeleted]. */
    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            expenseRepository.observe(expenseId).first()?.let { expense ->
                expenseRepository.delete(expense)
                photos.delete(expense.photoPath)
            }
            onDeleted()
        }
    }

    private companion object {
        const val TAG = "Odalo"
    }
}
