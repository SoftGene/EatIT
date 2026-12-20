package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.ProductDao
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.data.remote.createOpenFoodFactsApi
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductLookup
import cz.ap7mt.eatit.domain.model.ProductSource
import cz.ap7mt.eatit.testing.FakeProductDao
import cz.ap7mt.eatit.testing.TEST_CLOCK
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

/**
 * Barcode lookup: the local catalogue first, then Open Food Facts on a local fake server
 * that answers with the real responses from `src/test/resources/off`.
 */
class ProductLookupTest {

    private val server = MockWebServer()
    private val dao = FakeProductDao()
    private lateinit var repository: RoomProductRepository

    @Before
    fun setUp() {
        server.start()
        val api = createOpenFoodFactsApi(server.url("/").toString(), OkHttpClient())
        repository = RoomProductRepository(dao, api, TEST_CLOCK)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(code: Int, fixture: String) {
        val body = javaClass.getResource("/off/$fixture")!!.readText()
        server.enqueue(MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build())
    }

    private val juice = Product(
        id = 1,
        barcode = "8590014818781",
        name = "100% pomerančová šťáva",
        brand = "Hello",
        imageUrl = "https://images.openfoodfacts.org/images/products/859/001/481/8781/front_cs.6.200.jpg",
        source = ProductSource.OPEN_FOOD_FACTS,
    )

    @Test
    fun productInCatalogueIsFoundWithoutNetwork() = runTest {
        dao.insert(
            ProductEntity(
                barcode = "123", name = "Jogurt", brand = null, imageUrl = null,
                source = ProductSource.MANUAL, createdAt = Instant.EPOCH,
            )
        )

        val result = repository.lookUp("123")

        assertEquals(
            ProductLookup.Found(Product(1, "123", "Jogurt", null, null, ProductSource.MANUAL)),
            result,
        )
        assertEquals(0, server.requestCount)
    }

    @Test
    fun productFromOpenFoodFactsIsSavedToCatalogue() = runTest {
        respond(200, "product_czech.json")

        val result = repository.lookUp("8590014818781")

        assertEquals(ProductLookup.Found(juice), result)
        assertEquals(juice, repository.findByBarcode("8590014818781"))
    }

    @Test
    fun secondLookupNeedsNoNetwork() = runTest {
        respond(200, "product_czech.json")
        repository.lookUp("8590014818781")

        val again = repository.lookUp("8590014818781")

        assertEquals(ProductLookup.Found(juice), again)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun unknownBarcodeIsNotFound() = runTest {
        respond(404, "product_not_found.json")

        assertEquals(ProductLookup.NotFound, repository.lookUp("8593868002228"))
        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun productWithoutNameIsNotFound() = runTest {
        respond(200, "product_without_name.json")

        assertEquals(ProductLookup.NotFound, repository.lookUp("8590001072769"))
        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun tooManyRequestsIsRateLimited() = runTest {
        respond(429, "rate_limited.json")

        assertEquals(ProductLookup.RateLimited, repository.lookUp("8590014818781"))
    }

    @Test
    fun otherHttpErrorIsServerError() = runTest {
        respond(503, "product_not_found.json")

        assertEquals(ProductLookup.ServerError, repository.lookUp("8590014818781"))
    }

    @Test
    fun unreadableAnswerIsParseError() = runTest {
        // The rate-limit body has "status": "failure", a string where a number is expected.
        respond(200, "rate_limited.json")

        assertEquals(ProductLookup.ParseError, repository.lookUp("8590014818781"))
    }

    @Test
    fun unreachableServerIsNoConnection() = runTest {
        server.close()

        assertEquals(ProductLookup.NoConnection, repository.lookUp("8590014818781"))
    }

    @Test
    fun productSavedMeanwhileIsReused() = runTest {
        // Another lookup of the same code saved it while this one waited for OFF.
        respond(200, "product_czech.json")
        val api = createOpenFoodFactsApi(server.url("/").toString(), OkHttpClient())
        val racing = RoomProductRepository(RacingDao(dao), api, TEST_CLOCK)

        val result = racing.lookUp("8590014818781")

        assertEquals(ProductLookup.Found(juice.copy(name = "Uloženo dřív")), result)
        assertEquals(1, dao.rows.size)
    }

    /** Pretends a row with the same barcode appears right after the catalogue was checked. */
    private class RacingDao(private val inner: FakeProductDao) : ProductDao by inner {
        private var checked = false

        override suspend fun findByBarcode(barcode: String): ProductEntity? {
            val found = inner.findByBarcode(barcode)
            if (!checked && found == null) {
                checked = true
                inner.insert(
                    ProductEntity(
                        barcode = barcode, name = "Uloženo dřív", brand = "Hello",
                        imageUrl = "https://images.openfoodfacts.org/images/products/859/001/481/8781/front_cs.6.200.jpg",
                        source = ProductSource.OPEN_FOOD_FACTS, createdAt = Instant.EPOCH,
                    )
                )
                return null
            }
            return found
        }
    }
}
