package io.github.samuellct.odalo.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.components.AddFab
import io.github.samuellct.odalo.ui.components.OdaloBottomBar
import io.github.samuellct.odalo.ui.components.OdaloTopBar
import io.github.samuellct.odalo.ui.expense.ExpenseFormScreen
import io.github.samuellct.odalo.ui.expense.ExpenseListScreen
import io.github.samuellct.odalo.ui.fuel.FuelFormScreen
import io.github.samuellct.odalo.ui.fuel.FuelListScreen
import io.github.samuellct.odalo.ui.home.HomeScreen
import io.github.samuellct.odalo.ui.navigation.ExpenseFormRoute
import io.github.samuellct.odalo.ui.navigation.ExpensesRoute
import io.github.samuellct.odalo.ui.navigation.FuelFormRoute
import io.github.samuellct.odalo.ui.navigation.FuelRoute
import io.github.samuellct.odalo.ui.navigation.HomeRoute
import io.github.samuellct.odalo.ui.navigation.SettingsRoute
import io.github.samuellct.odalo.ui.navigation.Tab
import io.github.samuellct.odalo.ui.navigation.TripSetupRoute
import io.github.samuellct.odalo.ui.navigation.TripsRoute
import io.github.samuellct.odalo.ui.navigation.VehicleRoute
import io.github.samuellct.odalo.ui.navigation.route
import io.github.samuellct.odalo.ui.settings.RestoreResultMessage
import io.github.samuellct.odalo.ui.settings.SettingsScreen
import io.github.samuellct.odalo.ui.trips.TripSetupScreen
import io.github.samuellct.odalo.ui.trips.TripsScreen
import io.github.samuellct.odalo.ui.vehicle.VehicleScreen

private const val FADE_MS = 150

/** Top of the UI: the four tabs with their shared bars, plus the vehicle, settings and fill-up screens. */
@Composable
fun OdaloRoot(viewModel: AppViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        AppState.Loading -> Box(Modifier.fillMaxSize())
        // First launch: the vehicle form is the whole app until it is saved, then the tabs appear.
        AppState.NoVehicle -> VehicleScreen(onBack = null, onSaved = {})
        is AppState.Ready -> TabsHost(vehicleName = current.vehicle.name)
    }
}

@Composable
private fun TabsHost(vehicleName: String) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = destination?.currentTab()
    val snackbar = remember { SnackbarHostState() }
    // The home page is long: its floating button shrinks to its icon once the page has scrolled.
    var homeScrolled by remember { mutableStateOf(false) }
    RestoreResultMessage(snackbar)

    Scaffold(
        topBar = {
            if (currentTab != null) {
                OdaloTopBar(
                    title = vehicleName,
                    onVehicleClick = { navController.navigate(VehicleRoute) { launchSingleTop = true } },
                    onSettingsClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                )
            }
        },
        bottomBar = {
            if (currentTab != null) {
                OdaloBottomBar(selected = currentTab, onSelect = { navController.navigateToTab(it) })
            }
        },
        floatingActionButton = {
            TabFab(currentTab, shrunk = currentTab == Tab.HOME && homeScrolled, navController::navigate)
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        // The bars apply the system insets themselves; vehicle and settings screens apply their own.
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            enterTransition = { fadeIn(tween(FADE_MS)) },
            exitTransition = { fadeOut(tween(FADE_MS)) },
            modifier = Modifier.padding(padding),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onOpenFill = { id -> navController.navigate(FuelFormRoute(id)) },
                    onOpenExpense = { id -> navController.navigate(ExpenseFormRoute(id)) },
                    onScrolledChange = { homeScrolled = it },
                )
            }
            composable<FuelRoute> { FuelListScreen(onOpen = { id -> navController.navigate(FuelFormRoute(id)) }) }
            composable<ExpensesRoute> {
                ExpenseListScreen(onOpen = { id -> navController.navigate(ExpenseFormRoute(id)) })
            }
            composable<TripsRoute> { TripsScreen(onOpenSetup = { navController.navigate(TripSetupRoute) }) }
            secondaryScreens(navController)
        }
    }
}

/** Screens opened from the tabs, each with its own back arrow and no bottom bar. */
private fun NavGraphBuilder.secondaryScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable<VehicleRoute> { VehicleScreen(onBack = back) }
    composable<SettingsRoute> {
        SettingsScreen(
            onBack = back,
            onOpenTripSetup = { navController.navigate(TripSetupRoute) { launchSingleTop = true } },
        )
    }
    composable<TripSetupRoute> { TripSetupScreen(onBack = back) }
    composable<FuelFormRoute> { FuelFormScreen(onBack = back) }
    composable<ExpenseFormRoute> { ExpenseFormScreen(onBack = back) }
}

/** The floating button of a tab: an expense on Dépenses, a fill-up anywhere else, none off the tabs. */
@Composable
private fun TabFab(tab: Tab?, shrunk: Boolean, navigate: (Any) -> Unit) {
    when (tab) {
        null -> Unit
        Tab.EXPENSES -> AddFab(
            label = stringResource(R.string.action_add_expense),
            onClick = { navigate(ExpenseFormRoute()) },
        )
        else -> AddFab(
            label = stringResource(R.string.action_add_fill),
            onClick = { navigate(FuelFormRoute()) },
            expanded = !shrunk,
        )
    }
}

private fun NavDestination.currentTab(): Tab? = Tab.entries.firstOrNull { hasRoute(it.route::class) }

/**
 * Tabs share one back stack rooted at Home: Back from another tab returns to Home,
 * Back from Home leaves the app, and each tab keeps its state when revisited.
 */
private fun NavHostController.navigateToTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
