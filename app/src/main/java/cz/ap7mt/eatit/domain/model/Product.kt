package cz.ap7mt.eatit.domain.model

/** Where the product data came from. */
enum class ProductSource {
    OPEN_FOOD_FACTS,
    MANUAL,
}

/**
 * A product from the local catalogue. One product can have many batches
 * (for example milk in the fridge and milk in the pantry).
 */
data class Product(
    val id: Long,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val source: ProductSource,
)
