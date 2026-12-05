package cz.ap7mt.eatit.testing

import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductSource
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** "Today" in every ViewModel test. */
val TODAY: LocalDate = LocalDate.of(2026, 12, 1)

/** A clock that always shows midnight of [TODAY]. */
val TEST_CLOCK: Clock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

fun product(
    id: Long,
    name: String,
    barcode: String? = null,
    brand: String? = null,
    source: ProductSource = ProductSource.MANUAL,
) = Product(id = id, barcode = barcode, name = name, brand = brand, imageUrl = null, source = source)

/** A batch of a product called [name] that expires in [days] days (null = no date). */
fun batch(
    id: Long,
    name: String,
    days: Long?,
    count: Int = 1,
    location: Location = Location.FRIDGE,
    product: Product = product(id = id, name = name),
) = Batch(
    id = id,
    product = product,
    location = location,
    count = count,
    expiryDate = days?.let { TODAY.plusDays(it) },
    addedAt = Instant.EPOCH,
)
