package cz.ap7mt.eatit.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Answer of `GET /api/v2/product/{barcode}`. [status] is 1 when the product was found,
 * 0 when not. Every field may be missing in real data, so all of them are nullable
 * or have a default.
 */
@Serializable
data class ProductResponseDto(
    val code: String? = null,
    val status: Int = 0,
    val product: ProductDto? = null,
)

/** Only the fields asked for in [cz.ap7mt.eatit.data.remote.OpenFoodFactsApi.FIELDS]. */
@Serializable
data class ProductDto(
    @SerialName("product_name") val productName: String? = null,
    @SerialName("product_name_cs") val productNameCs: String? = null,
    /** Comma-separated, for example "Ferrero, Nutella". */
    val brands: String? = null,
    @SerialName("image_front_small_url") val imageFrontSmallUrl: String? = null,
)
