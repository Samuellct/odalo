package io.github.samuellct.odalo.ui.vehicle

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.DateField
import io.github.samuellct.odalo.ui.components.FuelTypeField
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.messageText
import io.github.samuellct.odalo.ui.settings.RestoreResultMessage
import io.github.samuellct.odalo.ui.settings.SettingsMessages
import io.github.samuellct.odalo.ui.settings.SettingsViewModel
import io.github.samuellct.odalo.ui.settings.rememberRestoreFlow

/**
 * Vehicle form. With [onBack] it edits the vehicle and shows a back arrow; without it, it is the
 * first screen of the app and creates the vehicle, or restores a backup made on another phone.
 */
@Composable
fun VehicleScreen(
    onBack: (() -> Unit)?,
    onSaved: () -> Unit = { onBack?.invoke() },
    viewModel: VehicleViewModel = hiltViewModel(),
    backupViewModel: SettingsViewModel = hiltViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val restore = if (onBack == null) {
        SettingsMessages(backupViewModel, snackbar)
        RestoreResultMessage(snackbar)
        rememberRestoreFlow(backupViewModel)
    } else {
        null
    }
    Scaffold(
        topBar = {
            if (onBack != null) {
                BackTopBar(title = stringResource(R.string.title_vehicle), onBack = onBack)
            } else {
                FirstVehicleTopBar()
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (viewModel.loaded) {
            VehicleFormContent(
                form = viewModel.form,
                errors = if (viewModel.showErrors) viewModel.form.errors() else emptySet(),
                onChange = viewModel::update,
                onSave = { viewModel.save(onSaved) },
                onRestore = restore,
                restoreEnabled = !backupViewModel.busy,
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
    onRestore: (() -> Unit)?,
    restoreEnabled: Boolean,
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
            supportingText = messageText(VehicleFieldError.NAME_REQUIRED in errors, R.string.error_name_required),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        FuelTypeField(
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
            supportingText = messageText(VehicleFieldError.TANK_INVALID in errors, R.string.error_tank_invalid),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        DateField(
            label = R.string.field_insurance,
            date = form.insuranceAnniversary,
            onSelect = { date -> onChange { copy(insuranceAnniversary = date) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(SpaceMd))
        FormActions(onSave, onRestore, restoreEnabled)
    }
}

/** Save, and on the first screen only, restore a backup instead of typing the vehicle. */
@Composable
private fun FormActions(
    onSave: () -> Unit,
    onRestore: (() -> Unit)?,
    restoreEnabled: Boolean,
) {
    // Square corners, as everywhere outside the floating button, fields and dialogs.
    Button(onClick = onSave, shape = RectangleShape, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.action_save))
    }
    onRestore?.let {
        TextButton(
            onClick = it,
            enabled = restoreEnabled,
            shape = RectangleShape,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.action_restore))
        }
    }
}
