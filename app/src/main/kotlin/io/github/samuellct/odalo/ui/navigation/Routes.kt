package io.github.samuellct.odalo.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

@Serializable data object FuelRoute

@Serializable data object ExpensesRoute

@Serializable data object TripsRoute

@Serializable data object VehicleRoute

@Serializable data object SettingsRoute

/** Permissions and checks that automatic trips need. */
@Serializable data object TripSetupRoute

/** Fill-up form: [id] 0 adds a fill-up, any other id edits that one. */
@Serializable data class FuelFormRoute(val id: Long = 0)

/** Expense form: [id] 0 adds an expense, any other id edits that one. */
@Serializable data class ExpenseFormRoute(val id: Long = 0)

/** Route of each bottom bar tab. */
val Tab.route: Any
    get() = when (this) {
        Tab.HOME -> HomeRoute
        Tab.FUEL -> FuelRoute
        Tab.EXPENSES -> ExpensesRoute
        Tab.TRIPS -> TripsRoute
    }
