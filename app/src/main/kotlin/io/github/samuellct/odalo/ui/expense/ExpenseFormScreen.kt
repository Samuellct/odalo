package io.github.samuellct.odalo.ui.expense

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.ChoiceField
import io.github.samuellct.odalo.ui.components.DateField
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.components.messageText

/** Expense form, to add an expense or edit a stored one; [onDone] follows a save or a delete. */
@Composable
fun ExpenseFormScreen(
    onBack: () -> Unit,
    onDone: () -> Unit = onBack,
    viewModel: ExpenseFormViewModel = hiltViewModel(),
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(
                    if (viewModel.isNew) R.string.title_new_expense else R.string.title_edit_expense,
                ),
                onBack = onBack,
                actions = {
                    if (!viewModel.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete_expense))
                        }
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val form = viewModel.form ?: return@Scaffold
        ExpenseFormContent(
            form = form,
            errors = if (viewModel.showErrors) form.errors() else emptySet(),
            viewModel = viewModel,
            onSave = { viewModel.save(onDone) },
            modifier = Modifier.padding(padding),
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.dialog_delete_expense)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete(onDone)
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun ExpenseFormContent(
    form: ExpenseForm,
    errors: Set<ExpenseFieldError>,
    viewModel: ExpenseFormViewModel,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onChange = viewModel::update
    Column(
        verticalArrangement = Arrangement.spacedBy(SpaceMd),
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin, vertical = SpaceLg),
    ) {
        DateField(
            label = R.string.field_date,
            date = form.date,
            onSelect = { date -> onChange { copy(date = date) } },
            modifier = Modifier.fillMaxWidth(),
        )
        NumberField(
            value = form.amount,
            onValueChange = { value -> onChange { copy(amount = value) } },
            label = R.string.field_amount,
            unit = R.string.unit_euro,
            error = when {
                ExpenseFieldError.AMOUNT_REQUIRED in errors -> R.string.error_amount_required
                ExpenseFieldError.AMOUNT_INVALID in errors -> R.string.error_amount_invalid
                else -> null
            },
            keyboardType = KeyboardType.Decimal,
        )
        ChoiceField(
            label = R.string.field_category,
            options = ExpenseCategory.entries,
            optionLabel = { it.label() },
            selected = form.category,
            error = R.string.error_category_required.takeIf { ExpenseFieldError.CATEGORY_REQUIRED in errors },
            onSelect = { category -> onChange { copy(category = category) } },
        )
        NumberField(
            value = form.odometer,
            onValueChange = { value -> onChange { copy(odometer = value) } },
            label = R.string.field_odometer,
            unit = R.string.unit_km,
            error = R.string.error_odometer_invalid.takeIf { ExpenseFieldError.ODOMETER_INVALID in errors },
            keyboardType = KeyboardType.Number,
        )
        OutlinedTextField(
            value = form.note,
            onValueChange = { value -> onChange { copy(note = value) } },
            label = { Text(stringResource(R.string.field_note)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        InvoiceSection(form.photo, viewModel)
        Spacer(Modifier.height(SpaceSm))
        // Square corners, as everywhere outside the floating button, fields and dialogs.
        Button(onClick = onSave, shape = RectangleShape, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_save))
        }
    }
}

/** A one-line number with its unit; [error] is shown under it. */
@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes unit: Int,
    @StringRes error: Int?,
    keyboardType: KeyboardType,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        suffix = { Text(stringResource(unit)) },
        isError = error != null,
        supportingText = error?.let { messageText(true, it) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The invoice photo with its actions: camera, gallery, removal. */
@Composable
private fun InvoiceSection(photo: FormPhoto?, viewModel: ExpenseFormViewModel) {
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) viewModel.usePicture(viewModel.cameraTarget())
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(viewModel::usePicture)
    }
    InvoicePhotoField(
        photo = photo,
        busy = viewModel.photoBusy,
        failed = viewModel.photoFailed,
        load = viewModel::load,
        onTake = { takePhoto.launch(viewModel.cameraTarget()) },
        onPick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onRemove = viewModel::removePhoto,
    )
}
