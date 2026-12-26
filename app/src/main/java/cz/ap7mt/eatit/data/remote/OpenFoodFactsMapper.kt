package cz.ap7mt.eatit.data.remote

import cz.ap7mt.eatit.data.remote.dto.ProductResponseDto
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductSource

/**
 * An OFF answer as a catalogue product that is not saved yet (id 0), or null when OFF
 * does not know the product or knows it without any name: such a product is typed in by hand.
 * The scanned [barcode] is kept, because OFF may answer with a normalised code.
 */
fun ProductResponseDto.toProduct(barcode: String): Product? {
    if (status != STATUS_FOUND) return null
    val dto = product ?: return null
    val name = dto.productNameCs.orNullIfBlank() ?: dto.productName.orNullIfBlank() ?: return null
    return Product(
        id = 0,
        barcode = barcode,
        name = name,
        // "Ferrero, Nutella" -> "Ferrero": the first brand is the maker.
        brand = dto.brands?.substringBefore(',').orNullIfBlank(),
        imageUrl = dto.imageFrontSmallUrl.orNullIfBlank()?.takeIf(::isHttps),
        source = ProductSource.OPEN_FOOD_FACTS,
    )
}

private const val STATUS_FOUND = 1

/** The image loader opens local files and content of other apps too; OFF must not choose those. */
private fun isHttps(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

private fun String?.orNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
