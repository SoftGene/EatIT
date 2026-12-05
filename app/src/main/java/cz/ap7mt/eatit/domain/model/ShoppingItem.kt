package cz.ap7mt.eatit.domain.model

/**
 * A line on the shopping list. [productId] links it to the catalogue when the
 * item was added from a known product; free text items have null.
 */
data class ShoppingItem(
    val id: Long,
    val productId: Long?,
    val name: String,
    val checked: Boolean,
)
