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

/** New batch; [barcode] comes from the scanner (block 4), null when adding by hand. */
@Serializable
data class AddBatchRoute(val barcode: String? = null)

@Serializable
data class EditBatchRoute(val batchId: Long)