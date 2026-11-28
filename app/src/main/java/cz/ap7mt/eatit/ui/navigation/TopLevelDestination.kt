package cz.ap7mt.eatit.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import cz.ap7mt.eatit.R

/** The three bottom-navigation tabs, in display order. */
enum class TopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    INVENTORY(InventoryRoute, R.string.tab_inventory, R.drawable.ic_inventory),
    SHOPPING(ShoppingRoute, R.string.tab_shopping, R.drawable.ic_shopping),
    STATS(StatsRoute, R.string.tab_stats, R.drawable.ic_stats),
}