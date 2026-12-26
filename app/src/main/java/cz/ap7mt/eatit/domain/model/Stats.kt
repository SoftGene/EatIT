package cz.ap7mt.eatit.domain.model

/** What the statistics cover. */
enum class StatsPeriod {
    LAST_30_DAYS,
    ALL,
}

/** Pieces eaten and thrown away in one period. */
data class Stats(
    val eaten: Int = 0,
    val thrown: Int = 0,
    /** The products thrown away most, the worst first. */
    val topThrown: List<ThrownProduct> = emptyList(),
) {
    val isEmpty: Boolean
        get() = eaten + thrown == 0

    /** Thrown away out of everything consumed, 0..1; null when nothing was consumed. */
    val thrownShare: Double?
        get() = if (isEmpty) null else thrown.toDouble() / (eaten + thrown)
}

data class ThrownProduct(val productId: Long, val name: String, val count: Int)
