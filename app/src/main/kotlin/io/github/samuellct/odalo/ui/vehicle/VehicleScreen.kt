package io.github.samuellct.odalo.ui.vehicle

import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import io.github.samuellct.odalo.domain.model.FuelType
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.format.FrenchFormat
import java.time.LocalDate

/**
 * Vehicle form. With [onBack] it edits the vehicle and shows a back arrow; without it, it is the
 * first screen of the app and creates the vehicle.
 */
@Composable
fun VehicleScreen(
    onBack: (() -> Unit)?,
    onSaved: () -> Unit = { onBack?.invoke() },
    viewModel: VehicleViewModel = hiltViewModel(),
) {
    Scaffold(
        topBar = {
            if (onBack != null) {
                BackTopBar(title = stringResource(R.string.title_vehicle), onBack = onBack)
            } else {
                FirstVehicleTopBar()
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (viewModel.loaded) {
            VehicleFormContent(
                form = viewModel.form,
                errors = if (viewModel.showErrors) viewModel.form.errors() else emptySet(),
                onChange = viewModel::update,
                onSave = { viewModel.save(onSaved) },
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FirstVehicleTopBar() {
    Column {
        TopAppBar(
            title = { Text(stringResource(R.string.title_vehicle)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Hairline()
    }
}

@Composable
private fun VehicleFormContent(
    form: VehicleForm,
    errors: Set<VehicleFieldError>,
    onChange: (VehicleForm.() -> VehicleForm) -> Unit,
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
        OutlinedTextField(
            value = form.name,
            onValueChange = { value -> onChange { copy(name = value) } },
            label = { Text(stringResource(R.string.field_vehicle_name)) },
            isError = VehicleFieldError.NAME_REQUIRED in errors,
            supportingText = errorText(VehicleFieldError.NAME_REQUIRED in errors, R.string.error_name_required),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        FuelField(
            selected = form.fuelType,
            isError = VehicleFieldError.FUEL_REQUIRED in errors,
            onSelect = { fuel -> onChange { copy(fuelType = fuel) } },
        )
        OutlinedTextField(
            value = form.tankLitres,
            onValueChange = { value -> onChange { copy(tankLitres = value) } },
            label = { Text(stringResource(R.string.field_tank)) },
            suffix = { Text(stringResource(R.string.unit_litre)) },
            isError = VehicleFieldError.TANK_INVALID in errors,
            supportingText = errorText(VehicleFieldError.TANK_INVALID in errors, R.string.error_tank_invalid),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        InsuranceDateField(
            date = form.insuranceAnniversary,
            onSelect = { date -> onChange { copy(insuranceAnniversary = date) } },
        )
        Spacer(Modifier.height(SpaceMd))
        // Square corners, as everywhere outside the floating button, fields and dialogs.
        Button(onClick = onSave, shape = RectangleShape, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_save))
        }
    }
}

private fun errorText(show: Boolean, @StringRes message: Int): (@Composable () -> Unit)? =
    if (show) {
        { Text(stringResource(message)) }
    } else {
        null
    }

@StringRes
private fun FuelType.label(): Int = when (this) {
    FuelType.GAZOLE -> R.string.fuel_gazole
    FuelType.SP95 -> R.string.fuel_sp95
    FuelType.SP95_E10 -> R.string.fuel_sp95_e10
    FuelType.SP98 -> R.string.fuel_sp98
    FuelType.E85 -> R.string.fuel_e85
    FuelType.GPLC -> R.string.fuel_gplc
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FuelField(
    selected: FuelType?,
    isError: Boolean,
    onSelect: (FuelType) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.let { stringResource(it.label()) }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.field_fuel)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = isError,
            supportingText = errorText(isError, R.string.error_fuel_required),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FuelType.entries.forEach { fuel ->
                DropdownMenuItem(
                    text = { Text(stringResource(fuel.label())) },
                    onClick = {
                        onSelect(fuel)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InsuranceDateField(
    date: LocalDate?,
    onSelect: (LocalDate) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Release) open = true }
    }
    OutlinedTextField(
        value = date?.let(FrenchFormat::date).orEmpty(),
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(R.string.field_insurance)) },
        trailingIcon = {
            IconButton(onClick = { open = true }) {
                Icon(painterResource(R.drawable.ic_calendar), stringResource(R.string.action_choose_date))
            }
        },
        singleLine = true,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth(),
    )
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date?.let(FrenchFormat::dateToDatePickerMillis))
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onSelect(FrenchFormat.datePickerMillisToDate(it)) }
                        open = false
                    },
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}
