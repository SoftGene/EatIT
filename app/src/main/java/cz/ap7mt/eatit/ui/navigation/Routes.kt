package cz.ap7mt.eatit.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object InventoryRoute

@Serializable
object ShoppingRoute

@Serializable
object StatsRoute

@Serializable
object SettingsRoute

@Serializable
data class BatchDetailRoute(val batchId: Long)