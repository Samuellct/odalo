package io.github.samuellct.odalo.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.samuellct.odalo.R

/** The four destinations of the bottom bar, in display order. */
enum class Tab(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val selectedIcon: Int,
) {
    HOME(R.string.nav_home, R.drawable.ic_home, R.drawable.ic_home_filled),
    FUEL(R.string.nav_fuel, R.drawable.ic_fuel, R.drawable.ic_fuel_filled),
    EXPENSES(R.string.nav_expenses, R.drawable.ic_wallet, R.drawable.ic_wallet_filled),
    TRIPS(R.string.nav_trips, R.drawable.ic_route, R.drawable.ic_route_filled),
}
