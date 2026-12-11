package io.github.samuellct.odalo.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.model.FuelType
import io.github.samuellct.odalo.ui.format.FrenchFormat
import java.time.LocalDate
import java.time.LocalTime

/** Supporting text of a field: the message when [show] is true, nothing otherwise. */
fun messageText(show: Boolean, @StringRes message: Int): (@Composable () -> Unit)? =
    if (show) {
        { Text(stringResource(message)) }
    } else {
        null
    }

@StringRes
fun FuelType.label(): Int = when (this) {
    FuelType.GAZOLE -> R.string.fuel_gazole
    FuelType.SP95 -> R.string.fuel_sp95
    FuelType.SP95_E10 -> R.string.fuel_sp95_e10
    FuelType.SP98 -> R.string.fuel_sp98
    FuelType.E85 -> R.string.fuel_e85
    FuelType.GPLC -> R.string.fuel_gplc
}

/** Fuel grade picked from the list of French grades. */
@Composable
fun FuelTypeField(
    selected: FuelType?,
    isError: Boolean,
    onSelect: (FuelType) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceField(
        label = R.string.field_fuel,
        options = FuelType.entries,
        optionLabel = { it.label() },
        selected = selected,
        error = R.string.error_fuel_required.takeIf { isError },
        onSelect = onSelect,
        modifier = modifier,
    )
}

/** One value picked from a fixed list, in a drop-down menu; [error] is shown under the field. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceField(
    @StringRes label: Int,
    options: List<T>,
    optionLabel: (T) -> Int,
    selected: T?,
    @StringRes error: Int?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = selected?.let { stringResource(optionLabel(it)) }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = error != null,
            supportingText = error?.let { messageText(true, it) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(optionLabel(option))) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** Date shown as 15/07/2026; a tap anywhere on the field opens the date picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    @StringRes label: Int,
    date: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    PickerField(
        label = label,
        value = date?.let(FrenchFormat::date).orEmpty(),
        icon = R.drawable.ic_calendar,
        iconDescription = R.string.action_choose_date,
        onOpen = { open = true },
        modifier = modifier,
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

/** Time shown as 07:05; a tap opens a 24-hour time picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(
    @StringRes label: Int,
    time: LocalTime,
    onSelect: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    PickerField(
        label = label,
        value = FrenchFormat.time(time),
        icon = R.drawable.ic_schedule,
        iconDescription = R.string.action_choose_time,
        onOpen = { open = true },
        modifier = modifier,
    )
    if (open) {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSelect(LocalTime.of(state.hour, state.minute))
                        open = false
                    },
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            text = { TimePicker(state = state) },
        )
    }
}

@Composable
private fun PickerField(
    @StringRes label: Int,
    value: String,
    @DrawableRes icon: Int,
    @StringRes iconDescription: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Release) onOpen() }
    }
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(label)) },
        trailingIcon = {
            IconButton(onClick = onOpen) {
                Icon(painterResource(icon), stringResource(iconDescription))
            }
        },
        singleLine = true,
        interactionSource = interaction,
        modifier = modifier,
    )
}

/** A whole-row switch: the label and the switch toggle together. */
@Composable
fun SwitchRow(
    @StringRes label: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}
