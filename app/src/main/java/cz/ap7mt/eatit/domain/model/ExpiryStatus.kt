package cz.ap7mt.eatit.domain.model

/**
 * Expiry state of a batch. The declaration order is the sort order of the
 * inventory list: expired first, batches without a date last.
 */
enum class ExpiryStatus {
    EXPIRED,
    TODAY,
    SOON,
    OK,
    NO_DATE,
}
