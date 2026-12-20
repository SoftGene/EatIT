package cz.ap7mt.eatit.data.remote

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/**
 * The Retrofit client against a local fake server: which URL and headers it sends
 * and how it reads the answers. Bodies are shortened copies of real OFF responses.
 */
class OpenFoodFactsApiTest {

    private val server = MockWebServer()
    private lateinit var api: OpenFoodFactsApi

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder()
            .addInterceptor(UserAgentInterceptor("EatIT/9.9 (test)"))
            .build()
        api = createOpenFoodFactsApi(server.url("/").toString(), client)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(code: Int, body: String) {
        server.enqueue(
            MockResponse.Builder()
                .code(code)
                .addHeader("Content-Type", "application/json")
                .body(body)
                .build()
        )
    }

    @Test
    fun asksForOneProductWithOnlyTheFieldsWeUse() = runTest {
        respond(200, NUTELLA)

        api.getProduct("3017620422003")

        val url = server.takeRequest().url
        assertEquals("/api/v2/product/3017620422003", url.encodedPath)
        assertEquals("code,product_name,product_name_cs,brands,image_front_small_url", url.queryParameter("fields"))
    }

    @Test
    fun sendsUserAgent() = runTest {
        respond(200, NUTELLA)

        api.getProduct("3017620422003")

        assertEquals("EatIT/9.9 (test)", server.takeRequest().headers["User-Agent"])
    }

    @Test
    fun readsFoundProduct() = runTest {
        respond(200, NUTELLA)

        val response = api.getProduct("3017620422003")

        assertEquals(1, response.status)
        assertEquals("3017620422003", response.code)
        val product = response.product!!
        assertEquals("Nutella", product.productName)
        assertNull(product.productNameCs)
        assertEquals("Ferrero, Nutella", product.brands)
        assertEquals(
            "https://images.openfoodfacts.org/images/products/301/762/042/2003/front_en.879.200.jpg",
            product.imageFrontSmallUrl,
        )
    }

    @Test
    fun skipsFieldsItDoesNotKnow() = runTest {
        respond(
            200,
            """{"code":"8590014812352","product":{"brands":"Hello","code":"8590014812352","ecoscore_tags":["a"],""" +
                """"product_name":"Ovocný Sirup Pomeranč","product_name_cs":"Ovocný Sirup Pomeranč"},""" +
                """"status":1,"status_verbose":"product found"}""",
        )

        val response = api.getProduct("8590014812352")

        assertEquals("Ovocný Sirup Pomeranč", response.product?.productNameCs)
    }

    @Test
    fun unknownBarcodeIsHttp404() = runTest {
        respond(404, """{"code":"8593868002228","status":0,"status_verbose":"product not found"}""")

        val error = runCatching { api.getProduct("8593868002228") }.exceptionOrNull()

        assertEquals(404, (error as HttpException).code())
    }

    @Test
    fun userAgentNamesAppVersionAndContact() {
        assertEquals(
            "EatIT/1.0 (https://github.com/SoftGene/EatIT)",
            openFoodFactsUserAgent(versionName = "1.0", contactUrl = "https://github.com/SoftGene/EatIT"),
        )
    }

    private companion object {
        const val NUTELLA =
            """{"code":"3017620422003","product":{"brands":"Ferrero, Nutella","code":"3017620422003",""" +
                """"image_front_small_url":"https://images.openfoodfacts.org/images/products/301/762/042/2003/front_en.879.200.jpg",""" +
                """"product_name":"Nutella"},"status":1,"status_verbose":"product found"}"""
    }
}
