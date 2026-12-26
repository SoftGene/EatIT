package cz.ap7mt.eatit.data.remote

import cz.ap7mt.eatit.data.remote.dto.ProductResponseDto
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The mapper on real Open Food Facts answers. Files in `src/test/resources/off` were saved on
 * 2026-12-20 from `GET https://world.openfoodfacts.org/api/v2/product/{barcode}?fields=` +
 * [OpenFoodFactsApi.FIELDS], unchanged:
 * - `product_czech.json` — 8590014818781, Czech juice with `product_name_cs` and two brands;
 * - `product_name_only.json` — 3017620422003, Nutella: no Czech name, two brands;
 * - `product_extra_fields.json` — 8590014812352, one brand and a key we did not ask for;
 * - `product_without_name.json` — 8590001072769, found but with no name at all;
 * - `product_not_found.json` — 8593868002228, the HTTP 404 answer with `status: 0`.
 * In every real product found the Czech name equals `product_name`, so the rule
 * "Czech name first" has its own hand-written cases at the end.
 */
class OpenFoodFactsMapperTest {

    private fun fixture(name: String): ProductResponseDto {
        val text = javaClass.getResource("/off/$name")!!.readText()
        return openFoodFactsJson.decodeFromString(ProductResponseDto.serializer(), text)
    }

    private fun parse(text: String): ProductResponseDto =
        openFoodFactsJson.decodeFromString(ProductResponseDto.serializer(), text)

    @Test
    fun czechProductKeepsItsNameFirstBrandAndPhoto() {
        val product = fixture("product_czech.json").toProduct("8590014818781")

        assertEquals(
            Product(
                id = 0,
                barcode = "8590014818781",
                name = "100% pomerančová šťáva",
                brand = "Hello",
                imageUrl = "https://images.openfoodfacts.org/images/products/859/001/481/8781/front_cs.6.200.jpg",
                source = ProductSource.OPEN_FOOD_FACTS,
            ),
            product,
        )
    }

    @Test
    fun productWithoutCzechNameUsesProductName() {
        val product = fixture("product_name_only.json").toProduct("3017620422003")

        assertEquals("Nutella", product?.name)
        assertEquals("Ferrero", product?.brand)
    }

    @Test
    fun singleBrandIsTakenWhole() {
        val product = fixture("product_extra_fields.json").toProduct("8590014812352")

        assertEquals("Ovocný Sirup Pomeranč", product?.name)
        assertEquals("Hello", product?.brand)
    }

    @Test
    fun productWithoutAnyNameCountsAsNotFound() {
        assertNull(fixture("product_without_name.json").toProduct("8590001072769"))
    }

    @Test
    fun notFoundAnswerGivesNoProduct() {
        assertNull(fixture("product_not_found.json").toProduct("8593868002228"))
    }

    @Test
    fun scannedBarcodeIsKept() {
        // OFF may answer with a normalised code; the catalogue is searched by what was scanned.
        val response = parse("""{"code":"0012345678905","status":1,"product":{"product_name":"Test"}}""")

        assertEquals("012345678905", response.toProduct("012345678905")?.barcode)
    }

    @Test
    fun czechNameWinsOverOtherName() {
        val response = parse(
            """{"status":1,"product":{"product_name":"Orange juice","product_name_cs":"Pomerančový džus"}}"""
        )

        assertEquals("Pomerančový džus", response.toProduct("1")?.name)
    }

    @Test
    fun blankCzechNameFallsBackToProductName() {
        val response = parse("""{"status":1,"product":{"product_name":" Nutella ","product_name_cs":"  "}}""")

        assertEquals("Nutella", response.toProduct("1")?.name)
    }

    @Test
    fun photoIsTakenOverHttpsOnly() {
        // The address comes from the network and the image loader can also open files of the app.
        fun photo(url: String): String? =
            parse("""{"status":1,"product":{"product_name":"Test","image_front_small_url":"$url"}}""")
                .toProduct("1")!!.imageUrl

        assertEquals("https://images.openfoodfacts.org/a.jpg", photo("https://images.openfoodfacts.org/a.jpg"))
        assertEquals(null, photo("http://images.openfoodfacts.org/a.jpg"))
        assertEquals(null, photo("file:///data/data/cz.ap7mt.eatit/databases/eatit.db"))
        assertEquals(null, photo("content://contacts/people/1"))
        assertEquals(null, photo("not an address"))
    }

    @Test
    fun longTextIsCut() {
        // Anyone can edit Open Food Facts, and a row over 2 MB cannot be read back from the database.
        val long = "A".repeat(3_000_000)
        val product = parse("""{"status":1,"product":{"product_name":"$long","brands":"$long"}}""").toProduct("1")

        assertEquals("A".repeat(150), product?.name)
        assertEquals("A".repeat(150), product?.brand)
    }

    @Test
    fun cutDoesNotLeaveHalfOfAnEmoji() {
        val start = "A".repeat(149)

        assertEquals(start, parse("""{"status":1,"product":{"product_name":"$start🥛"}}""").toProduct("1")?.name)
    }

    @Test
    fun lineBreaksAndInvisibleCharactersAreRemoved() {
        // \u202E turns the direction of the text around it, \u0000 is a control character.
        val response = parse("""{"status":1,"product":{"product_name":"Mléko\n\u202Etučné\u0000  2 %"}}""")

        assertEquals("Mléko tučné 2 %", response.toProduct("1")?.name)
    }

    @Test
    fun nameOfInvisibleCharactersCountsAsNoName() {
        assertNull(parse("""{"status":1,"product":{"product_name":"\u200B\u202E\n"}}""").toProduct("1"))
    }

    @Test
    fun tooLongPhotoAddressIsRefused() {
        val url = "https://images.openfoodfacts.org/" + "a".repeat(3_000_000)
        val response = parse("""{"status":1,"product":{"product_name":"Test","image_front_small_url":"$url"}}""")

        assertEquals("Test", response.toProduct("1")?.name)
        assertNull(response.toProduct("1")?.imageUrl)
    }

    @Test
    fun blankBrandAndPhotoBecomeNull() {
        val response = parse(
            """{"status":1,"product":{"product_name":"Test","brands":" ","image_front_small_url":""}}"""
        )

        val product = response.toProduct("1")
        assertEquals("Test", product?.name)
        assertNull(product?.brand)
        assertNull(product?.imageUrl)
    }
}
