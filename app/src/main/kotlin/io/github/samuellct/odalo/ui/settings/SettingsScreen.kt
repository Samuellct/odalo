package io.github.samuellct.odalo.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SectionLabel
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd

/** Settings, one titled section per topic. The sections are filled as their features arrive. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { BackTopBar(title = stringResource(R.string.title_settings), onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin),
        ) {
            Spacer(Modifier.height(SpaceLg))
            SettingsSection(stringResource(R.string.settings_section_period))
            SettingsSection(stringResource(R.string.settings_section_trips))
        }
    }
}

@Composable
private fun SettingsSection(title: String) {
    SectionLabel(title)
    Spacer(Modifier.height(SpaceMd))
    Hairline()
    Spacer(Modifier.height(SpaceLg))
}
