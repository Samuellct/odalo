package io.github.samuellct.odalo.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.samuellct.odalo.ui.components.AddFab
import io.github.samuellct.odalo.ui.components.DataTable
import io.github.samuellct.odalo.ui.components.EventRow
import io.github.samuellct.odalo.ui.components.FabClearance
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.HeroFigure
import io.github.samuellct.odalo.ui.components.MonthBars
import io.github.samuellct.odalo.ui.components.OdaloBottomBar
import io.github.samuellct.odalo.ui.components.OdaloTopBar
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SectionLabel
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.navigation.Tab
import io.github.samuellct.odalo.ui.theme.OdaloTheme

/**
 * Debug-only screen that reproduces the approved home screen comp with its sample figures,
 * so the theme can be checked on the phone in light and dark mode before real data exists.
 * Launch: adb shell am start -n io.github.samuellct.odalo/.debug.ThemeSpecimenActivity
 */
class ThemeSpecimenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { OdaloTheme { HomeSpecimen() } }
    }
}

private val sampleBars = listOf(0.45f, 0.35f, 0.5f, 0.65f, 0.5f, 0.85f, 0.58f, 0.4f, 0.55f, 0.72f, 0.92f, 0.62f)

@Composable
private fun HomeSpecimen() {
    val scroll = rememberScrollState()
    val atTop by remember { derivedStateOf { scroll.value == 0 } }
    Scaffold(
        topBar = { OdaloTopBar(title = "Clio IV", onVehicleClick = {}, onSettingsClick = {}) },
        bottomBar = { OdaloBottomBar(selected = Tab.HOME, onSelect = {}) },
        floatingActionButton = { AddFab(label = "Ajouter un plein", onClick = {}, expanded = atTop) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(horizontal = ScreenMargin),
        ) {
            Spacer(Modifier.height(SpaceMd))
            HeroFigure(label = "Conso moyenne · 2026", value = "6,4", unit = "L/100 km")
            Spacer(Modifier.height(SpaceMd))
            Hairline()
            Spacer(Modifier.height(SpaceMd))
            SectionLabel("Derniers événements")
            Spacer(Modifier.height(SpaceSm))
            val colors = MaterialTheme.colorScheme
            EventRow("Plein", colors.primary, "04 déc. · 41,20 L · 69,59 €", onClick = {})
            Hairline()
            EventRow("Trajet", colors.tertiary, "03 déc. · 27,3 km", onClick = {})
            Hairline()
            EventRow("Dépense", colors.secondary, "02 déc. · Lavage · 12,00 €", onClick = {})
            Hairline()
            Spacer(Modifier.height(SpaceMd))
            SectionLabel("Coût par mois")
            Spacer(Modifier.height(SpaceMd))
            MonthBars(
                values = sampleBars,
                currentIndex = 11,
                initials = "JFMAMJJASOND".map { it.toString() },
                description = "Coût par mois",
            )
            Spacer(Modifier.height(SpaceMd))
            DataTable(
                headers = listOf("MOIS", "CARBURANT", "DÉPENSES", "TOTAL"),
                rows = listOf(
                    listOf("Décembre", "69,59 €", "20,40 €", "89,99 €"),
                    listOf("Novembre", "131,51 €", "8,40 €", "139,91 €"),
                    listOf("Octobre", "61,47 €", "0,00 €", "61,47 €"),
                ),
                weights = listOf(1.2f, 1f, 1f, 1f),
            )
            // Room for the floating button under the last row: 56dp button + 2 x 16dp margins.
            Spacer(Modifier.height(FabClearance))
        }
    }
}
