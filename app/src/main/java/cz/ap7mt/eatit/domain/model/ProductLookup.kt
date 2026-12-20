package cz.ap7mt.eatit.domain.model

/** What looking up a barcode gave: a product, or the reason there is none. */
sealed interface ProductLookup {

    /** From the local catalogue, or from Open Food Facts and saved to the catalogue. */
    data class Found(val product: Product) : ProductLookup

    /** Open Food Facts does not know the barcode, or knows it without a name. */
    data object NotFound : ProductLookup

    /** No network, or the server did not answer in time. */
    data object NoConnection : ProductLookup

    /** HTTP 429: more than Open Food Facts allows per minute. */
    data object RateLimited : ProductLookup

    /** Any other HTTP error. */
    data object ServerError : ProductLookup

    /** The answer came but could not be read. */
    data object ParseError : ProductLookup
}
