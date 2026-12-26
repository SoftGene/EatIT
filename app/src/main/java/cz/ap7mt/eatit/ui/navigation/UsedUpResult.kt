package cz.ap7mt.eatit.ui.navigation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.StateFlow

/**
 * What the detail leaves for the inventory when its last pieces were taken: the detail closes at
 * once, so the inventory asks about the shopping list. [handle] belongs to the inventory's back
 * stack entry, so the result survives rotation and process death until the inventory takes it.
 */
class UsedUpResult(private val handle: SavedStateHandle) {

    /** The product that was used up; null when there is nothing new. */
    val productId: StateFlow<Long?> = handle.getStateFlow(KEY_PRODUCT_ID, null)

    fun set(productId: Long) {
        handle[KEY_PRODUCT_ID] = productId
    }

    /** The inventory has taken the result: it must not come back after a rotation. */
    fun clear() {
        handle[KEY_PRODUCT_ID] = null
    }

    private companion object {
        const val KEY_PRODUCT_ID = "used_up_product_id"
    }
}
