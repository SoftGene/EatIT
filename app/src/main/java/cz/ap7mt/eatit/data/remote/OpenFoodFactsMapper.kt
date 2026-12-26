package cz.ap7mt.eatit.data.remote

import cz.ap7mt.eatit.data.remote.dto.ProductResponseDto
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductSource
import cz.ap7mt.eatit.domain.model.ProductText

/**
 * An OFF answer as a catalogue product that is not saved yet (id 0), or null when OFF
 * does not know the product or knows it without any name: such a product is typed in by hand.
 * The scanned [barcode] is kept, because OFF may answer with a normalised code.
 * Texts are cleaned and cut by [ProductText]: anyone can write anything to OFF.
 */
fun ProductResponseDto.toProduct(barcode: String): Product? {
    if (status != STATUS_FOUND) return null
    val dto = product ?: return null
    val name = ProductText.clean(dto.productNameCs) ?: ProductText.clean(dto.productName) ?: return null
    return Product(
        id = 0,
        barcode = barcode,
        name = name,
        // "Ferrero, Nutella" -> "Ferrero": the first brand is the maker.
        brand = ProductText.clean(dto.brands?.substringBefore(',')),
        imageUrl = dto.imageFrontSmallUrl?.trim()?.takeIf(::isPhotoAddress),
        source = ProductSource.OPEN_FOOD_FACTS,
    )
}

private const val STATUS_FOUND = 1

/** Real addresses have about 90 characters. */
private const val MAX_URL_LENGTH = 500

/** The image loader opens local files and content of other apps too; OFF must not choose those. */
private fun isPhotoAddress(url: String): Boolean =
    url.length <= MAX_URL_LENGTH && url.startsWith("https://", ignoreCase = true)
