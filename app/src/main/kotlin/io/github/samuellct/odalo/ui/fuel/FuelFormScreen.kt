package io.github.samuellct.odalo.ui.fuel

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.DateField
import io.github.samuellct.odalo.ui.components.FuelTypeField
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.components.SwitchRow
import io.github.samuellct.odalo.ui.components.TimeField
import io.github.samuellct.odalo.ui.components.messageText
import io.github.samuellct.odalo.ui.format.FrenchNumbers

/** Fill-up form, to add a fill-up or edit a stored one; [onDone] follows a save or a delete. */
@Composable
fun FuelFormScreen(
    onBack: () -> Unit,
    onDone: () -> Unit = onBack,
    viewModel: FuelFormViewModel = hiltViewModel(),
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(if (viewModel.isNew) R.string.title_new_fill else R.string.title_edit_fill),
                onBack = onBack,
                actions = {
                    if (!viewModel.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete_fill))
                        }
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val form = viewModel.form ?: return@Scaffold
        val previousKm = viewModel.previousOdometerKm
        val warnings = if (viewModel.shownWarnings.isEmpty()) emptySet() else form.warnings(previousKm)
        FuelFormContent(
            form = form,
            errors = if (viewModel.showErrors) form.errors() else emptySet(),
            warnings = warnings,
            previousOdometerKm = previousKm,
            saveAnyway = warnings.isNotEmpty() && warnings == viewModel.shownWarnings,
            onChange = viewModel::update,
            onSave = { viewModel.save(onDone) },
            modifier = Modifier.padding(padding),
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.dialog_delete_fill)) },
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
private fun FuelFormContent(
    form: FuelForm,
    errors: Set<FuelFieldError>,
    warnings: Set<FuelFieldWarning>,
    previousOdometerKm: Int?,
    saveAnyway: Boolean,
    onChange: (FuelForm.() -> FuelForm) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(SpaceMd),
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin, vertical = SpaceLg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(SpaceSm)) {
            DateField(
                label = R.string.field_date,
                date = form.dateTime.toLocalDate(),
                onSelect = { date -> onChange { copy(dateTime = date.atTime(dateTime.toLocalTime())) } },
                modifier = Modifier.weight(1f),
            )
            TimeField(
                label = R.string.field_time,
                time = form.dateTime.toLocalTime(),
                onSelect = { time -> onChange { copy(dateTime = dateTime.toLocalDate().atTime(time)) } },
                modifier = Modifier.weight(1f),
            )
        }
        OdometerField(form, errors, warnings, previousOdometerKm, onChange)
        AmountsRow(form, errors, warnings, onChange)
        FuelTypeField(
            selected = form.fuelType,
            isError = FuelFieldError.FUEL_REQUIRED in errors,
            onSelect = { fuel -> onChange { copy(fuelType = fuel) } },
        )
        OutlinedTextField(
            value = form.station,
            onValueChange = { value -> onChange { copy(station = value) } },
            label = { Text(stringResource(R.string.field_station)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Column {
            SwitchRow(
                label = R.string.field_full,
                checked = form.isFull,
                onCheckedChange = { checked -> onChange { copy(isFull = checked) } },
            )
            SwitchRow(
                label = R.string.field_previous_missed,
                checked = form.previousMissed,
                onCheckedChange = { checked -> onChange { copy(previousMissed = checked) } },
            )
        }
        Spacer(Modifier.height(SpaceSm))
        // Square corners, as everywhere outside the floating button, fields and dialogs.
        Button(onClick = onSave, shape = RectangleShape, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (saveAnyway) R.string.action_save_anyway else R.string.action_save))
        }
    }
}

@Composable
private fun OdometerField(
    form: FuelForm,
    errors: Set<FuelFieldError>,
    warnings: Set<FuelFieldWarning>,
    previousOdometerKm: Int?,
    onChange: (FuelForm.() -> FuelForm) -> Unit,
) {
    val invalid = FuelFieldError.ODOMETER_INVALID in errors
    val previousKm = previousOdometerKm?.takeIf { FuelFieldWarning.ODOMETER_BELOW_PREVIOUS in warnings }
    OutlinedTextField(
        value = form.odometer,
        onValueChange = { value -> onChange { copy(odometer = value) } },
        label = { Text(stringResource(R.string.field_odometer)) },
        suffix = { Text(stringResource(R.string.unit_km)) },
        isError = invalid,
        supportingText = when {
            invalid -> messageText(true, R.string.error_odometer_invalid)
            previousKm != null ->
                warningText(stringResource(R.string.warning_odometer_below, FrenchNumbers.km(previousKm)))
            else -> null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AmountsRow(
    form: FuelForm,
    errors: Set<FuelFieldError>,
    warnings: Set<FuelFieldWarning>,
    onChange: (FuelForm.() -> FuelForm) -> Unit,
) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(SpaceSm)) {
            AMOUNT_FIELDS.forEach { spec ->
                AmountField(
                    spec = spec,
                    form = form,
                    invalid = spec.error in errors || FuelFieldError.AMOUNTS_MISSING in errors,
                    onChange = onChange,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val message = when {
            FuelFieldError.AMOUNTS_MISSING in errors -> R.string.error_amounts_missing
            AMOUNT_FIELDS.any { it.error in errors } -> AMOUNT_FIELDS.first { it.error in errors }.errorMessage
            else -> null
        }
        when {
            message != null -> Text(
                stringResource(message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = SpaceMd, top = SpaceSm),
            )
            FuelFieldWarning.TOTAL_MISMATCH in warnings -> Text(
                stringResource(R.string.warning_total_mismatch),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(start = SpaceMd, top = SpaceSm),
            )
        }
    }
}

private class AmountSpec(
    val field: AmountField,
    @StringRes val label: Int,
    @StringRes val suffix: Int?,
    val error: FuelFieldError,
    @StringRes val errorMessage: Int,
)

private val AMOUNT_FIELDS = listOf(
    AmountSpec(
        AmountField.LITRES,
        R.string.field_litres,
        null,
        FuelFieldError.LITRES_INVALID,
        R.string.error_litres_invalid,
    ),
    AmountSpec(
        AmountField.UNIT_PRICE,
        R.string.field_unit_price,
        R.string.unit_euro,
        FuelFieldError.UNIT_PRICE_INVALID,
        R.string.error_unit_price_invalid,
    ),
    AmountSpec(
        AmountField.TOTAL,
        R.string.field_total,
        R.string.unit_euro,
        FuelFieldError.TOTAL_INVALID,
        R.string.error_total_invalid,
    ),
)

@Composable
private fun AmountField(
    spec: AmountSpec,
    form: FuelForm,
    invalid: Boolean,
    onChange: (FuelForm.() -> FuelForm) -> Unit,
    modifier: Modifier = Modifier,
) {
    val computed = form.computed == spec.field
    val computedState = stringResource(R.string.state_computed)
    // The value worked out from the two others is shown in the muted ink, so it reads as derived.
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    OutlinedTextField(
        value = form.text(spec.field),
        onValueChange = { value -> onChange { withAmount(spec.field, value) } },
        label = { Text(stringResource(spec.label), maxLines = 1) },
        suffix = spec.suffix?.let { suffix -> { Text(stringResource(suffix)) } },
        isError = invalid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        colors = if (computed) {
            OutlinedTextFieldDefaults.colors(focusedTextColor = muted, unfocusedTextColor = muted)
        } else {
            OutlinedTextFieldDefaults.colors()
        },
        modifier = modifier.semantics { if (computed) stateDescription = computedState },
    )
}

private fun warningText(message: String): @Composable () -> Unit = {
    Text(message, color = MaterialTheme.colorScheme.tertiary)
}
