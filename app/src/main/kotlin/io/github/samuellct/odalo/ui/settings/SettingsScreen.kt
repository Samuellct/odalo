package io.github.samuellct.odalo.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.components.BackTopBar

/** Settings screen. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { BackTopBar(title = stringResource(R.string.title_settings), onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        )
    }
}
