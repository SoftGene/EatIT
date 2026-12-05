package cz.ap7mt.eatit.domain.expiry

import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DigestBuilderTest {

    private val today = LocalDate.of(2026, 12, 1)
    private val threshold = 2
    private var nextId = 1L

    /** A batch of [name] that expires in [days] days (null = no date). */
    private fun batch(name: String, days: Long?, count: Int = 1): Batch {
        val id = nextId++
        return Batch(
            id = id,
            product = Product(
                id = id,
                barcode = null,
                name = name,
                brand = null,
                imageUrl = null,
                source = ProductSource.MANUAL,
            ),
            location = Location.FRIDGE,
            count = count,
            expiryDate = days?.let { today.plusDays(it) },
            addedAt = Instant.EPOCH,
        )
    }

    private fun build(vararg batches: Batch): Digest? =
        DigestBuilder.build(batches.toList(), today, threshold)

    @Test
    fun emptyInventoryGivesNoDigest() {
        assertNull(build())
    }

    @Test
    fun nothingEndingSoonGivesNoDigest() {
        assertNull(build(batch("Kečup", days = -1), batch("Rýže", days = 10), batch("Sůl", days = null)))
    }

    @Test
    fun onlyEndingToday() {
        assertEquals(Digest(listOf("Mléko"), emptyList(), 0), build(batch("Mléko", days = 0)))
    }

    @Test
    fun onlyEndingSoonSortedByDate() {
        assertEquals(
            Digest(emptyList(), listOf("Jogurt", "Sýr"), 0),
            build(batch("Sýr", days = 2), batch("Jogurt", days = 1)),
        )
    }

    @Test
    fun endingTodayAndSoon() {
        assertEquals(
            Digest(listOf("Mléko"), listOf("Šunka"), 0),
            build(batch("Šunka", days = 1), batch("Mléko", days = 0)),
        )
    }

    @Test
    fun showsCountWhenMoreThanOnePiece() {
        assertEquals(Digest(listOf("Jogurt ×3"), emptyList(), 0), build(batch("Jogurt", days = 0, count = 3)))
    }

    @Test
    fun sameDateIsSortedByName() {
        assertEquals(
            Digest(listOf("Chléb", "Rohlíky"), emptyList(), 0),
            build(batch("Rohlíky", days = 0), batch("Chléb", days = 0)),
        )
    }

    @Test
    fun showsAtMostFiveItemsTodayFirst() {
        val digest = build(
            batch("Sýr", days = 2),
            batch("Jogurt", days = 1),
            batch("Mléko", days = 0),
            batch("Šunka", days = 2),
            batch("Kefír", days = 1),
            batch("Tvaroh", days = 0),
            batch("Máslo", days = 2),
        )
        assertEquals(
            Digest(listOf("Mléko", "Tvaroh"), listOf("Jogurt", "Kefír", "Máslo"), 2),
            digest,
        )
    }
}
