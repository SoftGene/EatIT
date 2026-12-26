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

@Serializable
object BarcodeScannerRoute

/** Opened from the form; gives the date back through [DateScanResult]. */
@Serializable
object DateScannerRoute

/** New batch; [barcode] is typed or scanned and looked up by the form, null when adding by hand. */
@Serializable
data class AddBatchRoute(val barcode: String? = null)

@Serializable
data class EditBatchRoute(val batchId: Long)