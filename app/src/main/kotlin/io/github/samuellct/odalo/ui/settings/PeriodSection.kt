package io.github.samuellct.odalo.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import io.github.samuellct.odalo.ui.components.ListRowMinHeight
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm

/**
 * Calendar or insurance year. The insurance year needs the vehicle's anniversary date: without it
 * that line is disabled and the calendar year applies, whatever was chosen before.
 */
@Composable
internal fun PeriodSection(viewModel: PeriodSettingsViewModel = hiltViewModel()) {
    val setting by viewModel.setting.collectAsStateWithLifecycle()
    SettingsSection(stringResource(R.string.settings_section_period)) {
        setting?.let { current ->
            Column(Modifier.selectableGroup()) {
                AnalysisPeriod.entries.forEach { period ->
                    val window = viewModel.currentWindow(period, current)
                    PeriodRow(
                        label = stringResource(period.label()),
                        value = window ?: stringResource(R.string.period_insurance_missing),
                        selected = current.windows.period == period,
                        enabled = window != null,
                        onSelect = { viewModel.choose(period) },
                    )
                }
            }
        }
    }
}

private fun AnalysisPeriod.label(): Int = when (this) {
    AnalysisPeriod.CALENDAR_YEAR -> R.string.period_calendar_year
    AnalysisPeriod.INSURANCE_YEAR -> R.string.period_insurance_year
}

/** One choice of the period: its label, the window it gives today, and a radio button. */
@Composable
private fun PeriodRow(
    label: String,
    value: String,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ListRowMinHeight)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = SpaceSm),
    ) {
        SettingsRowText(
            label = label,
            value = value,
            status = null,
            statusColor = MaterialTheme.colorScheme.onSurfaceVariant,
            alpha = if (enabled) 1f else DISABLED_ALPHA,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(SpaceMd))
        // The whole line is the control: the button only shows the state.
        RadioButton(selected = selected, onClick = null, enabled = enabled)
    }
}
